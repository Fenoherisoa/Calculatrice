package com.rfcoffice.calculatorvault.data.collector

import android.content.Context
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import com.rfcoffice.calculatorvault.data.local.entity.CallDirection
import com.rfcoffice.calculatorvault.data.local.entity.CallLogBackupEntity

sealed class CallLogSyncResult {
    data class Success(val collected: List<CallLogBackupEntity>) : CallLogSyncResult()
    data object PermissionDenied : CallLogSyncResult()
    data class Error(val reason: String) : CallLogSyncResult()
}

/**
 * Queries official Android CallLog.Calls ContentProvider after verifying READ_CALL_LOG permission.
 */
class CallLogCollector(private val context: Context) {

    fun collectCallLogs(): CallLogSyncResult {
        if (!PermissionAndRoleHelper.hasCallLogReadPermission(context)) {
            return CallLogSyncResult.PermissionDenied
        }

        val canResolveContacts = PermissionAndRoleHelper.hasContactsReadPermission(context)
        val contactCache = mutableMapOf<String, String?>()
        val entries = mutableListOf<CallLogBackupEntity>()
        val now = System.currentTimeMillis()

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DURATION,
            CallLog.Calls.DATE
        )

        return try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val cachedNameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val durationIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)

                while (cursor.moveToNext()) {
                    val number = cursor.getString(numberIdx).orEmpty().ifBlank { "Private Number" }
                    val cachedName = cursor.getString(cachedNameIdx)?.takeIf { it.isNotBlank() }
                    val resolvedName = cachedName ?: if (canResolveContacts && number != "Private Number") {
                        contactCache.getOrPut(number) { lookupContactName(number) }
                    } else {
                        null
                    }

                    val direction = when (cursor.getInt(typeIdx)) {
                        CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                        CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                        CallLog.Calls.VOICEMAIL_TYPE -> CallDirection.VOICEMAIL
                        else -> CallDirection.MISSED
                    }

                    entries += CallLogBackupEntity(
                        systemCallId = cursor.getLong(idIdx),
                        phoneNumber = number,
                        contactName = resolvedName,
                        callType = direction,
                        durationSeconds = cursor.getLong(durationIdx).coerceAtLeast(0L),
                        timestamp = cursor.getLong(dateIdx),
                        backedUpAt = now
                    )
                }
            }
            CallLogSyncResult.Success(entries)
        } catch (se: SecurityException) {
            CallLogSyncResult.PermissionDenied
        } catch (t: Throwable) {
            CallLogSyncResult.Error(t.message ?: "Failed to query Call Log provider.")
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
