package com.rfcoffice.calculatorvault.di

import android.content.Context
import com.rfcoffice.calculatorvault.data.backup.VaultRepository
import com.rfcoffice.calculatorvault.data.collector.CallLogCollector
import com.rfcoffice.calculatorvault.data.collector.SmsCollector
import com.rfcoffice.calculatorvault.data.local.VaultDatabase
import com.rfcoffice.calculatorvault.security.BiometricAuthManager
import com.rfcoffice.calculatorvault.security.KeystoreManager
import com.rfcoffice.calculatorvault.security.PinSecurityManager
import com.rfcoffice.calculatorvault.worker.BackupScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val keystoreManager = KeystoreManager(appContext)
    val pinSecurityManager = PinSecurityManager(appContext, keystoreManager)
    val biometricAuthManager = BiometricAuthManager(appContext)

    private val database: VaultDatabase by lazy {
        VaultDatabase.getInstance(appContext, keystoreManager)
    }

    private val smsCollector = SmsCollector(appContext)
    private val callLogCollector = CallLogCollector(appContext)
    val backupScheduler = BackupScheduler(appContext)

    val repository: VaultRepository by lazy {
        VaultRepository(
            context = appContext,
            database = database,
            keystoreManager = keystoreManager,
            smsCollector = smsCollector,
            callLogCollector = callLogCollector
        )
    }
}
