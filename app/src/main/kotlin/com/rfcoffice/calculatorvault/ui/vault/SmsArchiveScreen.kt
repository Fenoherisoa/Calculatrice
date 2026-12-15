package com.rfcoffice.calculatorvault.ui.vault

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfcoffice.calculatorvault.data.local.entity.SmsBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsDirection
import com.rfcoffice.calculatorvault.ui.theme.RfcColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmsArchiveScreen(
    viewModel: VaultViewModel,
    onRequestSmsPermissions: () -> Unit
) {
    val messages by viewModel.smsList.collectAsState()
    val query by viewModel.smsQuery.collectAsState()
    val filter by viewModel.smsDirectionFilter.collectAsState()
    var showConsentModal by remember { mutableStateOf(false) }

    val hasSmsPermission = viewModel.hasSmsPermission()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasSmsPermission) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RfcColors.CharcoalSurface, RoundedCornerShape(14.dp))
                    .border(1.dp, RfcColors.AmberWarn.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Permission Explanation Required",
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Grant READ_SMS to archive your own received and sent SMS messages locally. This app has no internet permission and never transmits records off your device.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Button(
                    onClick = { showConsentModal = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
                ) {
                    Text("Review & Grant SMS Permission", color = RfcColors.DeepBlack)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (hasSmsPermission) viewModel.syncSmsArchive()
                    else showConsentModal = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise),
                modifier = Modifier.weight(1f)
            ) {
                Text("Sync Device SMS", color = RfcColors.DeepBlack, fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RfcColors.CharcoalSurface, RoundedCornerShape(12.dp))
                .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "System SMS restore is unavailable",
                color = RfcColors.PureWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "This app is not a full SMS client and will not request the default SMS role. Restore encrypted .rfcvault files into this vault instead.",
                color = RfcColors.TextSecondary,
                fontSize = 11.sp
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateSmsQuery(it) },
            label = { Text("Search sender, contact, or message") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filter == null,
                onClick = { viewModel.updateSmsFilter(null) },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RfcColors.Turquoise,
                    selectedLabelColor = RfcColors.DeepBlack
                )
            )
            FilterChip(
                selected = filter == SmsDirection.INCOMING,
                onClick = { viewModel.updateSmsFilter(SmsDirection.INCOMING) },
                label = { Text("Received") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RfcColors.Turquoise,
                    selectedLabelColor = RfcColors.DeepBlack
                )
            )
            FilterChip(
                selected = filter == SmsDirection.OUTGOING,
                onClick = { viewModel.updateSmsFilter(SmsDirection.OUTGOING) },
                label = { Text("Sent") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RfcColors.Turquoise,
                    selectedLabelColor = RfcColors.DeepBlack
                )
            )
        }

        if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("No SMS records archived yet.", color = RfcColors.PureWhite, fontWeight = FontWeight.Medium)
                Text(
                    "Tap 'Sync Device SMS' after granting READ_SMS, or restore an encrypted .rfcvault backup.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages, key = { it.id }) { sms ->
                    SmsRowCard(
                        sms = sms,
                        onSaveRecord = { viewModel.pinSmsToSavedRecords(sms) }
                    )
                }
            }
        }
    }

    if (showConsentModal) {
        AlertDialog(
            onDismissRequest = { showConsentModal = false },
            containerColor = RfcColors.CharcoalSurface,
            title = { Text("SMS Access Explanation", color = RfcColors.PureWhite) },
            text = {
                Text(
                    "RFC CALCULATOR VAULT requests READ_SMS and optional READ_CONTACTS solely to copy your own messages into this device's encrypted archive. No data ever leaves your phone.",
                    color = RfcColors.TextSecondary,
                    fontSize = 13.sp
                )
            },
            dismissButton = {
                TextButton(onClick = { showConsentModal = false }) {
                    Text("Decline", color = RfcColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConsentModal = false
                        onRequestSmsPermissions()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
                ) {
                    Text("Continue", color = RfcColors.DeepBlack)
                }
            }
        )
    }
}

@Composable
private fun SmsRowCard(
    sms: SmsBackupEntity,
    onSaveRecord: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RfcColors.CharcoalSurface, RoundedCornerShape(14.dp))
            .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sms.contactName?.let { "$it (${sms.address})" } ?: sms.address,
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "${if (sms.direction == SmsDirection.INCOMING) "Received" else "Sent"} · ${formatter.format(Date(sms.timestamp))}",
                    color = if (sms.direction == SmsDirection.INCOMING) RfcColors.TurquoiseBright else RfcColors.MetallicSilver,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onSaveRecord) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = "Save to Saved Records",
                    tint = RfcColors.TurquoiseBright
                )
            }
        }
        Text(
            text = sms.body,
            color = RfcColors.PureWhite.copy(alpha = 0.9f),
            fontSize = 13.sp
        )
    }
}
