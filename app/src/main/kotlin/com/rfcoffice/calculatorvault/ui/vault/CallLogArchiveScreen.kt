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
import com.rfcoffice.calculatorvault.data.local.entity.CallDirection
import com.rfcoffice.calculatorvault.data.local.entity.CallLogBackupEntity
import com.rfcoffice.calculatorvault.ui.theme.RfcColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CallLogArchiveScreen(
    viewModel: VaultViewModel,
    onRequestCallPermissions: () -> Unit
) {
    val calls by viewModel.callLogs.collectAsState()
    val query by viewModel.callQuery.collectAsState()
    val filter by viewModel.callDirectionFilter.collectAsState()
    var showConsentModal by remember { mutableStateOf(false) }

    val hasCallPerm = viewModel.hasCallPermission()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasCallPerm) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RfcColors.CharcoalSurface, RoundedCornerShape(14.dp))
                    .border(1.dp, RfcColors.AmberWarn.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Call History Permission Explanation",
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Grant READ_CALL_LOG (and optional READ_CONTACTS) to archive incoming, outgoing, and missed call records into your encrypted offline database.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Button(
                    onClick = { showConsentModal = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
                ) {
                    Text("Review & Grant Call Log Permission", color = RfcColors.DeepBlack)
                }
            }
        }

        Button(
            onClick = {
                if (hasCallPerm) viewModel.syncCallArchive()
                else showConsentModal = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sync Device Call History", color = RfcColors.DeepBlack, fontWeight = FontWeight.SemiBold)
        }

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateCallQuery(it) },
            label = { Text("Search number or contact name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                null to "All",
                CallDirection.INCOMING to "Incoming",
                CallDirection.OUTGOING to "Outgoing",
                CallDirection.MISSED to "Missed"
            ).forEach { (dir, label) ->
                FilterChip(
                    selected = filter == dir,
                    onClick = { viewModel.updateCallFilter(dir) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RfcColors.Turquoise,
                        selectedLabelColor = RfcColors.DeepBlack
                    )
                )
            }
        }

        if (calls.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("No call records archived yet.", color = RfcColors.PureWhite, fontWeight = FontWeight.Medium)
                Text(
                    "Tap 'Sync Device Call History' after granting Call Log permission.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(calls, key = { it.id }) { call ->
                    CallRowCard(
                        call = call,
                        onSaveRecord = { viewModel.pinCallToSavedRecords(call) }
                    )
                }
            }
        }
    }

    if (showConsentModal) {
        AlertDialog(
            onDismissRequest = { showConsentModal = false },
            containerColor = RfcColors.CharcoalSurface,
            title = { Text("Call History Consent", color = RfcColors.PureWhite) },
            text = {
                Text(
                    "RFC CALCULATOR VAULT reads call logs solely to store an encrypted local archive on your own phone. No records are ever transmitted off-device.",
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
                        onRequestCallPermissions()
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
private fun CallRowCard(
    call: CallLogBackupEntity,
    onSaveRecord: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val durationLabel = remember(call.durationSeconds) {
        val m = call.durationSeconds / 60
        val s = call.durationSeconds % 60
        if (m > 0) "${m}m ${s}s" else "${s}s"
    }
    val typeColor = when (call.callType) {
        CallDirection.MISSED, CallDirection.REJECTED -> RfcColors.ErrorCrimson
        CallDirection.INCOMING -> RfcColors.TurquoiseBright
        else -> RfcColors.MetallicSilver
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RfcColors.CharcoalSurface, RoundedCornerShape(14.dp))
            .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = call.contactName ?: call.phoneNumber,
                color = RfcColors.PureWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            if (call.contactName != null) {
                Text(text = call.phoneNumber, color = RfcColors.TextSecondary, fontSize = 12.sp)
            }
            Text(
                text = "${call.callType.name} · $durationLabel · ${formatter.format(Date(call.timestamp))}",
                color = typeColor,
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
}
