package com.rfcoffice.calculatorvault.ui.vault

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfcoffice.calculatorvault.data.backup.VaultRepository
import com.rfcoffice.calculatorvault.data.collector.PermissionAndRoleHelper
import com.rfcoffice.calculatorvault.data.local.entity.BackupHistoryEntity
import com.rfcoffice.calculatorvault.data.local.entity.CallDirection
import com.rfcoffice.calculatorvault.data.local.entity.CallLogBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordCategory
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsDirection
import com.rfcoffice.calculatorvault.security.BiometricAuthManager
import com.rfcoffice.calculatorvault.security.PinSecurityManager
import com.rfcoffice.calculatorvault.worker.BackupIntervalOption
import com.rfcoffice.calculatorvault.worker.BackupScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class VaultStatusBanner(
    val message: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModel(
    private val context: Context,
    private val repository: VaultRepository,
    private val pinSecurityManager: PinSecurityManager,
    private val biometricAuthManager: BiometricAuthManager,
    private val backupScheduler: BackupScheduler
) : ViewModel() {

    private val _smsQuery = MutableStateFlow("")
    val smsQuery: StateFlow<String> = _smsQuery.asStateFlow()

    private val _smsDirectionFilter = MutableStateFlow<SmsDirection?>(null)
    val smsDirectionFilter: StateFlow<SmsDirection?> = _smsDirectionFilter.asStateFlow()

    private val _callQuery = MutableStateFlow("")
    val callQuery: StateFlow<String> = _callQuery.asStateFlow()

    private val _callDirectionFilter = MutableStateFlow<CallDirection?>(null)
    val callDirectionFilter: StateFlow<CallDirection?> = _callDirectionFilter.asStateFlow()

    private val _savedQuery = MutableStateFlow("")
    val savedQuery: StateFlow<String> = _savedQuery.asStateFlow()

    private val _savedCategoryFilter = MutableStateFlow<SavedRecordCategory?>(null)
    val savedCategoryFilter: StateFlow<SavedRecordCategory?> = _savedCategoryFilter.asStateFlow()

    private val _statusBanner = MutableStateFlow<VaultStatusBanner?>(null)
    val statusBanner: StateFlow<VaultStatusBanner?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _scheduleOption = MutableStateFlow(backupScheduler.getSelectedInterval())
    val scheduleOption: StateFlow<BackupIntervalOption> = _scheduleOption.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(pinSecurityManager.isBiometricEnabled())
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _autoLockSeconds = MutableStateFlow(pinSecurityManager.getAutoLockTimeoutSeconds())
    val autoLockSeconds: StateFlow<Int> = _autoLockSeconds.asStateFlow()

    val smsList: StateFlow<List<SmsBackupEntity>> = combine(_smsQuery, _smsDirectionFilter) { q, dir ->
        q to dir
    }.flatMapLatest { (q, dir) ->
        repository.observeSms(q, dir)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val callLogs: StateFlow<List<CallLogBackupEntity>> = combine(_callQuery, _callDirectionFilter) { q, dir ->
        q to dir
    }.flatMapLatest { (q, dir) ->
        repository.observeCallLogs(q, dir)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedRecords: StateFlow<List<SavedRecordEntity>> = combine(_savedQuery, _savedCategoryFilter) { q, cat ->
        q to cat
    }.flatMapLatest { (q, cat) ->
        repository.observeSavedRecords(q, cat)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val smsCount: StateFlow<Int> = repository.observeSmsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val callCount: StateFlow<Int> = repository.observeCallCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val savedCount: StateFlow<Int> = repository.observeSavedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val backupHistory: StateFlow<List<BackupHistoryEntity>> = repository.observeBackupHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isBiometricSupported: Boolean = biometricAuthManager.isBiometricAvailable()

    fun hasSmsPermission(): Boolean = PermissionAndRoleHelper.hasSmsReadPermission(context)
    fun hasCallPermission(): Boolean = PermissionAndRoleHelper.hasCallLogReadPermission(context)

    fun updateSmsQuery(q: String) { _smsQuery.value = q }
    fun updateSmsFilter(dir: SmsDirection?) { _smsDirectionFilter.value = dir }

    fun updateCallQuery(q: String) { _callQuery.value = q }
    fun updateCallFilter(dir: CallDirection?) { _callDirectionFilter.value = dir }

    fun updateSavedQuery(q: String) { _savedQuery.value = q }
    fun updateSavedFilter(cat: SavedRecordCategory?) { _savedCategoryFilter.value = cat }

    fun decryptSavedBody(encryptedBody: String): String =
        repository.decryptRecordBody(encryptedBody)

    fun dismissBanner() { _statusBanner.value = null }

    fun savePrivateNote(title: String, body: String) {
        viewModelScope.launch {
            repository.createSavedRecord(
                title = title,
                plainBody = body,
                category = SavedRecordCategory.PRIVATE_NOTE
            ).onSuccess {
                _statusBanner.value = VaultStatusBanner("Record encrypted with AES-GCM and saved.")
            }.onFailure { err ->
                _statusBanner.value = VaultStatusBanner(err.message ?: "Failed to save record.", isError = true)
            }
        }
    }

    fun pinSmsToSavedRecords(sms: SmsBackupEntity) {
        viewModelScope.launch {
            val title = sms.contactName?.let { "$it (${sms.address})" } ?: sms.address
            repository.createSavedRecord(
                title = "SMS · $title",
                plainBody = sms.body,
                category = SavedRecordCategory.SMS_ARCHIVE_ITEM,
                sourceRef = sms.address
            ).onSuccess {
                _statusBanner.value = VaultStatusBanner("SMS encrypted into Saved Records.")
            }
        }
    }

    fun pinCallToSavedRecords(call: CallLogBackupEntity) {
        viewModelScope.launch {
            val label = call.contactName ?: call.phoneNumber
            repository.createSavedRecord(
                title = "Call · $label",
                plainBody = "${call.callType.name} call · ${call.phoneNumber} · Duration: ${call.durationSeconds}s",
                category = SavedRecordCategory.CALL_ARCHIVE_ITEM,
                sourceRef = call.phoneNumber
            ).onSuccess {
                _statusBanner.value = VaultStatusBanner("Call entry encrypted into Saved Records.")
            }
        }
    }

    fun deleteSavedRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedRecord(id)
            _statusBanner.value = VaultStatusBanner("Saved record deleted.")
        }
    }

    fun syncSmsArchive() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.syncSmsFromDevice()
                .onSuccess { added ->
                    _statusBanner.value = VaultStatusBanner("SMS archive synced ($added new records encrypted).")
                }
                .onFailure { err ->
                    _statusBanner.value = VaultStatusBanner(err.message ?: "SMS sync failed.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun syncCallArchive() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.syncCallsFromDevice()
                .onSuccess { added ->
                    _statusBanner.value = VaultStatusBanner("Call history synced ($added new records encrypted).")
                }
                .onFailure { err ->
                    _statusBanner.value = VaultStatusBanner(err.message ?: "Call log sync failed.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun exportEncryptedBackup(passphrase: String, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.exportEncryptedBackupFile(passphrase)
                .onSuccess { file ->
                    _statusBanner.value = VaultStatusBanner("Encrypted backup created: ${file.name}")
                    onFileReady(file)
                }
                .onFailure { err ->
                    _statusBanner.value = VaultStatusBanner(err.message ?: "Backup export failed.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun importEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.importEncryptedBackupFromUri(uri, passphrase)
                .onSuccess { summary ->
                    _statusBanner.value = VaultStatusBanner(
                        "Restored ${summary.smsRestored} SMS, ${summary.callsRestored} calls, and ${summary.savedRestored} saved records."
                    )
                }
                .onFailure { err ->
                    _statusBanner.value = VaultStatusBanner(err.message ?: "Restore failed.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun runManualFullBackup() {
        viewModelScope.launch {
            _isBusy.value = true
            val summary = repository.runScheduledBackup()
            _statusBanner.value = if (summary.errors.isEmpty()) {
                VaultStatusBanner("Local encrypted snapshot succeeded: ${summary.smsAdded} SMS, ${summary.callsAdded} calls added.")
            } else {
                VaultStatusBanner(
                    "Backup completed with notices: ${summary.errors.joinToString("; ")}",
                    isError = summary.smsAdded == 0 && summary.callsAdded == 0
                )
            }
            _isBusy.value = false
        }
    }

    fun setBackupSchedule(option: BackupIntervalOption) {
        backupScheduler.applySchedule(option)
        _scheduleOption.value = option
        _statusBanner.value = VaultStatusBanner("Offline backup schedule updated: ${option.label}")
    }

    fun toggleBiometric(enabled: Boolean) {
        pinSecurityManager.setBiometricEnabled(enabled)
        _biometricEnabled.value = enabled
    }

    fun setAutoLockSeconds(seconds: Int) {
        pinSecurityManager.setAutoLockTimeoutSeconds(seconds)
        _autoLockSeconds.value = seconds
    }

    fun changePin(currentPin: String, newPin: String): String? {
        return when (pinSecurityManager.verifyPin(currentPin)) {
            is PinSecurityManager.VerificationResult.Success -> {
                if (newPin.length !in 4..12 || !newPin.all { it.isDigit() }) {
                    "New PIN must be 4–12 digits."
                } else {
                    pinSecurityManager.updatePin(newPin)
                    _statusBanner.value = VaultStatusBanner("Vault PIN updated securely in Keystore.")
                    null
                }
            }
            is PinSecurityManager.VerificationResult.LockedOut -> "Too many failed attempts. Try again later."
            else -> "Current PIN is incorrect."
        }
    }
}
