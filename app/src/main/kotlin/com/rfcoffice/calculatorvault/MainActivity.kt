package com.rfcoffice.calculatorvault

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rfcoffice.calculatorvault.data.collector.PermissionAndRoleHelper
import com.rfcoffice.calculatorvault.ui.calculator.CalculatorScreen
import com.rfcoffice.calculatorvault.ui.calculator.CalculatorViewModel
import com.rfcoffice.calculatorvault.ui.theme.RfcCalculatorVaultTheme
import com.rfcoffice.calculatorvault.ui.vault.VaultShellScreen
import com.rfcoffice.calculatorvault.ui.vault.VaultViewModel

/**
 * Main activity hosting the disguised Calculator and the offline protected Vault.
 * Extends FragmentActivity for AndroidX BiometricPrompt compatibility.
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as RfcVaultApplication
        val container = app.container

        setContent {
            val isUnlocked by app.vaultUnlocked.collectAsState()
            var pendingUriCallback by remember { mutableStateOf<((Uri) -> Unit)?>(null) }

            LaunchedEffect(isUnlocked) {
                if (isUnlocked) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            RfcCalculatorVaultTheme {
                val calculatorVm: CalculatorViewModel = viewModel(
                    factory = remember {
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return CalculatorViewModel(container.pinSecurityManager) as T
                            }
                        }
                    }
                )

                val vaultVm: VaultViewModel = viewModel(
                    factory = remember {
                        object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return VaultViewModel(
                                    context = applicationContext,
                                    repository = container.repository,
                                    pinSecurityManager = container.pinSecurityManager,
                                    biometricAuthManager = container.biometricAuthManager,
                                    backupScheduler = container.backupScheduler
                                ) as T
                            }
                        }
                    }
                )

                val smsPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { grants ->
                    if (grants[Manifest.permission.READ_SMS] == true) {
                        vaultVm.syncSmsArchive()
                    }
                }

                val callPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { grants ->
                    if (grants[Manifest.permission.READ_CALL_LOG] == true) {
                        vaultVm.syncCallArchive()
                    }
                }

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { }

                val importPickerLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        pendingUriCallback?.invoke(uri)
                    }
                    pendingUriCallback = null
                }

                if (!isUnlocked) {
                    CalculatorScreen(
                        viewModel = calculatorVm,
                        onVaultUnlocked = {
                            app.setVaultUnlocked(true)
                        },
                        onRequestBiometricUnlock = {
                            container.biometricAuthManager.authenticate(
                                activity = this,
                                onSuccess = { app.setVaultUnlocked(true) },
                                onError = { }
                            )
                        }
                    )
                } else {
                    VaultShellScreen(
                        viewModel = vaultVm,
                        onLockVault = {
                            calculatorVm.refreshSecurityFlags()
                            app.setVaultUnlocked(false)
                        },
                        onRequestSmsPermissions = {
                            val perms = mutableListOf(
                                Manifest.permission.READ_SMS,
                                Manifest.permission.READ_CONTACTS
                            )
                            smsPermissionLauncher.launch(perms.toTypedArray())
                        },
                        onRequestCallPermissions = {
                            val perms = mutableListOf(
                                Manifest.permission.READ_CALL_LOG,
                                Manifest.permission.READ_CONTACTS
                            )
                            callPermissionLauncher.launch(perms.toTypedArray())
                        },
                        onRequestNotificationPermission = {
                            if (
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !PermissionAndRoleHelper.hasNotificationPermission(this)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onShareExportedFile = { file ->
                            val uri = FileProvider.getUriForFile(
                                this,
                                "${packageName}.fileprovider",
                                file
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/octet-stream"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(shareIntent, "Save Encrypted Backup"))
                        },
                        onOpenImportPicker = { callback ->
                            pendingUriCallback = callback
                            importPickerLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }
            }
        }
    }
}
