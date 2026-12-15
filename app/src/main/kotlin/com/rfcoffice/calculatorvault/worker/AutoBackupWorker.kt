package com.rfcoffice.calculatorvault.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rfcoffice.calculatorvault.R
import com.rfcoffice.calculatorvault.RfcVaultApplication
import com.rfcoffice.calculatorvault.data.collector.PermissionAndRoleHelper

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as RfcVaultApplication
        val summary = app.container.repository.runScheduledBackup()

        val title = if (summary.errors.isEmpty()) {
            "Calculator Archive Updated"
        } else {
            "Archive Backup Completed with Notices"
        }
        val body = if (summary.errors.isEmpty()) {
            "Encrypted ${summary.smsAdded} new SMS and ${summary.callsAdded} call records."
        } else {
            "Saved ${summary.smsAdded} SMS, ${summary.callsAdded} calls. Notice: ${summary.errors.joinToString(", ")}"
        }

        postNotification(title, body)
        return if (summary.errors.isEmpty() || summary.smsAdded > 0 || summary.callsAdded > 0) {
            Result.success()
        } else {
            Result.retry()
        }
    }

    private fun postNotification(title: String, message: String) {
        if (!PermissionAndRoleHelper.hasNotificationPermission(applicationContext)) return

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.notification_channel_backup),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = applicationContext.getString(R.string.notification_channel_backup_desc)
            }
            manager.createNotificationChannel(channel)
        }

        // Discreet notification icon and neutral wording to preserve vault privacy
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_save)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "rfc_vault_backup_status"
        private const val NOTIFICATION_ID = 2026
    }
}
