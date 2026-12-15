package com.rfcoffice.calculatorvault.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

enum class BackupIntervalOption(val label: String, val hours: Long) {
    DISABLED("Manual Only", 0L),
    EVERY_12_HOURS("Every 12 Hours", 12L),
    DAILY("Daily (24h)", 24L),
    WEEKLY("Weekly (7d)", 168L)
}

class BackupScheduler(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSelectedInterval(): BackupIntervalOption {
        val raw = prefs.getString(KEY_INTERVAL, BackupIntervalOption.DISABLED.name)
        return runCatching { BackupIntervalOption.valueOf(raw ?: "") }
            .getOrDefault(BackupIntervalOption.DISABLED)
    }

    fun applySchedule(option: BackupIntervalOption) {
        prefs.edit().putString(KEY_INTERVAL, option.name).apply()
        val workManager = WorkManager.getInstance(context)

        if (option == BackupIntervalOption.DISABLED) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(
            option.hours,
            TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun runImmediateBackup() {
        val request = OneTimeWorkRequestBuilder<AutoBackupWorker>().build()
        WorkManager.getInstance(context).enqueue(request)
    }

    companion object {
        private const val PREFS_NAME = "rfc_backup_schedule_prefs"
        private const val KEY_INTERVAL = "backup_interval"
        private const val UNIQUE_PERIODIC_WORK = "rfc_vault_periodic_backup"
    }
}
