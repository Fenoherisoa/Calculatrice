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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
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
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordCategory
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordEntity
import com.rfcoffice.calculatorvault.ui.theme.RfcColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SavedRecordsScreen(viewModel: VaultViewModel) {
    val records by viewModel.savedRecords.collectAsState()
    val query by viewModel.savedQuery.collectAsState()
    val filter by viewModel.savedCategoryFilter.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Saved Records",
                    color = RfcColors.PureWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Encrypted with AndroidKeyStore AES-256-GCM",
                    color = RfcColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = RfcColors.DeepBlack)
                Text("New Record", color = RfcColors.DeepBlack, fontWeight = FontWeight.SemiBold)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateSavedQuery(it) },
            label = { Text("Search saved records") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                null to "All",
                SavedRecordCategory.PRIVATE_NOTE to "Notes",
                SavedRecordCategory.SMS_ARCHIVE_ITEM to "Saved SMS",
                SavedRecordCategory.CALL_ARCHIVE_ITEM to "Saved Calls"
            ).forEach { (cat, label) ->
                FilterChip(
                    selected = filter == cat,
                    onClick = { viewModel.updateSavedFilter(cat) },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RfcColors.Turquoise,
                        selectedLabelColor = RfcColors.DeepBlack
                    )
                )
            }
        }

        if (records.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("No saved records yet.", color = RfcColors.PureWhite, fontWeight = FontWeight.Medium)
                Text(
                    "Tap 'New Record' to create an encrypted private entry, or save items from SMS Archive and Call History.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(records, key = { it.id }) { record ->
                    SavedRecordCard(
                        record = record,
                        decryptedBody = remember(record.encryptedBody) {
                            viewModel.decryptSavedBody(record.encryptedBody)
                        },
                        onDelete = { viewModel.deleteSavedRecord(record.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = RfcColors.CharcoalSurface,
            title = { Text("New Encrypted Record", color = RfcColors.PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Encrypted Content") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err.orEmpty(), color = RfcColors.ErrorCrimson, fontSize = 12.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = RfcColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank() || body.isBlank()) {
                            err = "Title and content are required."
                        } else {
                            viewModel.savePrivateNote(title, body)
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
                ) {
                    Text("Encrypt & Save", color = RfcColors.DeepBlack)
                }
            }
        )
    }
}

@Composable
private fun SavedRecordCard(
    record: SavedRecordEntity,
    decryptedBody: String,
    onDelete: () -> Unit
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
                    text = record.title,
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "${record.category.name} · ${formatter.format(Date(record.updatedAt))}",
                    color = RfcColors.TurquoiseBright,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete Record",
                    tint = RfcColors.TextSecondary
                )
            }
        }
        Text(
            text = decryptedBody,
            color = RfcColors.PureWhite.copy(alpha = 0.9f),
            fontSize = 13.sp
        )
    }
}
