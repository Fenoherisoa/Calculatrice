package com.rfcoffice.calculatorvault.data.collector

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import com.rfcoffice.calculatorvault.data.local.entity.SmsBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsDirection

sealed class SmsSyncResult {
    data class Success(val collected: List<SmsBackupEntity>) : SmsSyncResult()
    data object PermissionDenied : SmsSyncResult()
    data class Error(val reason: String) : SmsSyncResult()
}

/**
 * Reads device owner SMS records via Android Telephony.Sms ContentResolver
 * after verifying READ_SMS permission.
 */
class SmsCollector(private val context: Context) {

    fun collectDeviceSms(): SmsSyncResult {
        if (!PermissionAndRoleHelper.hasSmsReadPermission(context)) {
            return SmsSyncResult.PermissionDenied
        }

        val canResolveContacts = PermissionAndRoleHelper.hasContactsReadPermission(context)
        val contactCache = mutableMapOf<String, String?>()
        val results = mutableListOf<SmsBackupEntity>()
        val now = System.currentTimeMillis()

        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.READ
        )

        return try {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val typeIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val threadIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                val readIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)

                while (cursor.moveToNext()) {
                    val address = cursor.getString(addrIdx).orEmpty().ifBlank { "Unknown" }
                    val body = cursor.getString(bodyIdx).orEmpty()
                    val timestamp = cursor.getLong(dateIdx)
                    val type = cursor.getInt(typeIdx)
                    val direction = when (type) {
                        Telephony.Sms.MESSAGE_TYPE_INBOX -> SmsDirection.INCOMING
                        Telephony.Sms.MESSAGE_TYPE_SENT,
                        Telephony.Sms.MESSAGE_TYPE_OUTBOX,
                        Telephony.Sms.MESSAGE_TYPE_QUEUED -> SmsDirection.OUTGOING
                        else -> SmsDirection.DRAFT
                    }

                    val contactName = if (canResolveContacts && address != "Unknown") {
                        contactCache.getOrPut(address) { lookupContactName(address) }
                    } else {
                        null
                    }

                    results += SmsBackupEntity(
                        systemSmsId = cursor.getLong(idIdx),
                        address = address,
                        contactName = contactName,
                        body = body,
                        timestamp = timestamp,
                        direction = direction,
                        threadId = cursor.getLong(threadIdx),
                        isRead = cursor.getInt(readIdx) == 1,
                        backedUpAt = now
                    )
                }
            }
            SmsSyncResult.Success(results)
        } catch (se: SecurityException) {
            SmsSyncResult.PermissionDenied
        } catch (t: Throwable) {
            SmsSyncResult.Error(t.message ?: "Failed to query SMS provider.")
        }
    }

    private fun lookupContactName(phoneNumber: String): String? {
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
