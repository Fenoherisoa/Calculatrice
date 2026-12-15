package com.rfcoffice.calculatorvault.ui.vault

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfcoffice.calculatorvault.data.local.entity.BackupStatus
import com.rfcoffice.calculatorvault.ui.theme.RfcColors
import com.rfcoffice.calculatorvault.worker.BackupIntervalOption
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupCenterScreen(
    viewModel: VaultViewModel,
    onShareExportedFile: (File) -> Unit,
    onOpenImportPicker: (onUriPicked: (Uri) -> Unit) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val schedule by viewModel.scheduleOption.collectAsState()
    val history by viewModel.backupHistory.collectAsState()
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    var showExportDialog by remember { mutableStateOf(false) }
    var showNotificationRationale by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RfcColors.CharcoalSurface, RoundedCornerShape(16.dp))
                    .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Encrypted Local Backup & Restore",
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Exports use AES-256-GCM (.rfcvault) protected by a passphrase you choose. Restore verifies decryption before writing records.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export Encrypted", color = RfcColors.DeepBlack, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            onOpenImportPicker { uri ->
                                pendingRestoreUri = uri
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore File", color = RfcColors.TurquoiseBright)
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.runManualFullBackup() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Run Local Device Snapshot Now", color = RfcColors.PureWhite)
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RfcColors.CharcoalSurface, RoundedCornerShape(16.dp))
                    .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Scheduled Offline Snapshots (WorkManager)",
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "When enabled, scheduled snapshots read only the SMS and call-log sources you have authorized and save results in this encrypted on-device vault. Choose Manual Only to stop background snapshots.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BackupIntervalOption.entries.chunked(2).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowOptions.forEach { option ->
                                FilterChip(
                                    modifier = Modifier.weight(1f),
                                    selected = schedule == option,
                                    onClick = {
                                        viewModel.setBackupSchedule(option)
                                        if (option != BackupIntervalOption.DISABLED) {
                                            showNotificationRationale = true
                                        }
                                    },
                                    label = { Text(option.label, fontSize = 10.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RfcColors.Turquoise,
                                        selectedLabelColor = RfcColors.DeepBlack
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Verified Backup History",
                color = RfcColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }

        if (history.isEmpty()) {
            item {
                Text(
                    text = "No backup operations recorded yet.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            items(history, key = { it.id }) { entry ->
                val statusColor = when (entry.status) {
                    BackupStatus.SUCCESS -> RfcColors.EmeraldOk
                    BackupStatus.PARTIAL -> RfcColors.AmberWarn
                    BackupStatus.FAILED -> RfcColors.ErrorCrimson
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RfcColors.CharcoalSurface, RoundedCornerShape(12.dp))
                        .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(entry.destinationLabel, color = RfcColors.PureWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(entry.status.name, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "${entry.type.name} · ${entry.smsCount} SMS · ${entry.callCount} Calls · ${entry.savedCount} Saved · ${formatter.format(Date(entry.createdAt))}",
                        color = RfcColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    if (!entry.errorMessage.isNullOrBlank()) {
                        Text(entry.errorMessage, color = RfcColors.ErrorCrimson, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        PassphrasePromptDialog(
            title = "Encrypt Backup File (.rfcvault)",
            subtitle = "Choose a passphrase of at least 8 characters to encrypt this archive with AES-256-GCM.",
            confirmText = "Encrypt & Export",
            minimumLength = 8,
            onDismiss = { showExportDialog = false },
            onConfirm = { pass ->
                showExportDialog = false
                viewModel.exportEncryptedBackup(pass, onShareExportedFile)
            }
        )
    }

    if (showNotificationRationale) {
        AlertDialog(
            onDismissRequest = { showNotificationRationale = false },
            containerColor = RfcColors.CharcoalSurface,
            title = { Text("Backup status notifications", color = RfcColors.PureWhite) },
            text = {
                Text(
                    "Allow notifications to see local backup status while scheduled snapshots run. This permission does not send vault data anywhere.",
                    color = RfcColors.TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showNotificationRationale = false }) {
                    Text("Not now", color = RfcColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationRationale = false
                        onRequestNotificationPermission()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
                ) {
                    Text("Continue", color = RfcColors.DeepBlack)
                }
            }
        )
    }

    if (pendingRestoreUri != null) {
        val targetUri = pendingRestoreUri!!
        PassphrasePromptDialog(
            title = "Decrypt & Restore Backup",
            subtitle = "Enter the passphrase used when this .rfcvault file was exported.",
            confirmText = "Decrypt & Restore",
            onDismiss = { pendingRestoreUri = null },
            onConfirm = { pass ->
                pendingRestoreUri = null
                viewModel.importEncryptedBackup(targetUri, pass)
            }
        )
    }
}

@Composable
private fun PassphrasePromptDialog(
    title: String,
    subtitle: String,
    confirmText: String,
    minimumLength: Int = 4,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RfcColors.CharcoalSurface,
        title = { Text(title, color = RfcColors.PureWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, color = RfcColors.TextSecondary, fontSize = 12.sp)
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Backup Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err.orEmpty(), color = RfcColors.ErrorCrimson, fontSize = 12.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RfcColors.TextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (passphrase.length < minimumLength) {
                        err = "Passphrase must be at least $minimumLength characters."
                    } else {
                        onConfirm(passphrase)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
            ) {
                Text(confirmText, color = RfcColors.DeepBlack)
            }
        }
    )
}
