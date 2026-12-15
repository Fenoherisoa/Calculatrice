package com.rfcoffice.calculatorvault.ui.vault

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfcoffice.calculatorvault.ui.theme.RfcColors
import kotlinx.coroutines.delay
import java.io.File

enum class VaultTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Home", Icons.Outlined.Dashboard),
    SMS("SMS", Icons.Outlined.Sms),
    CALLS("Calls", Icons.Outlined.Call),
    SAVED("Saved", Icons.Outlined.BookmarkBorder),
    BACKUPS("Backup", Icons.Outlined.Backup),
    SECURITY("Security", Icons.Outlined.Security)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultShellScreen(
    viewModel: VaultViewModel,
    onLockVault: () -> Unit,
    onRequestSmsPermissions: () -> Unit,
    onRequestCallPermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onShareExportedFile: (File) -> Unit,
    onOpenImportPicker: (onUriPicked: (Uri) -> Unit) -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(VaultTab.DASHBOARD) }
    val banner by viewModel.statusBanner.collectAsState()
    val smsCount by viewModel.smsCount.collectAsState()
    val callCount by viewModel.callCount.collectAsState()
    val savedCount by viewModel.savedCount.collectAsState()
    val autoLockSeconds by viewModel.autoLockSeconds.collectAsState()

    // Track real user touch inactivity and lock the vault automatically
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lastInteractionMs, autoLockSeconds) {
        delay(autoLockSeconds * 1000L)
        onLockVault()
    }

    Scaffold(
        modifier = Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial)
                    lastInteractionMs = System.currentTimeMillis()
                }
            }
        },
        containerColor = RfcColors.DeepBlack,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "RFC CALCULATOR VAULT",
                            color = RfcColors.PureWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "RFC OFFICE · Offline AES-256-GCM",
                            color = RfcColors.TurquoiseBright,
                            fontSize = 11.sp
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onLockVault) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Lock Vault",
                            tint = RfcColors.TurquoiseBright
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RfcColors.CharcoalSurface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = RfcColors.CharcoalSurface,
                tonalElevation = 0.dp
            ) {
                VaultTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 10.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RfcColors.DeepBlack,
                            selectedTextColor = RfcColors.TurquoiseBright,
                            indicatorColor = RfcColors.Turquoise,
                            unselectedIconColor = RfcColors.MetallicSilver,
                            unselectedTextColor = RfcColors.MetallicSilver
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (banner != null) {
                val activeBanner = banner!!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .background(
                            color = if (activeBanner.isError) RfcColors.ErrorCrimson.copy(alpha = 0.14f)
                            else RfcColors.TurquoiseMuted,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            if (activeBanner.isError) RfcColors.ErrorCrimson else RfcColors.Turquoise,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeBanner.message,
                        color = RfcColors.PureWhite,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.dismissBanner() }) {
                        Text("Dismiss", color = RfcColors.TurquoiseBright, fontSize = 12.sp)
                    }
                }
            }

            when (activeTab) {
                VaultTab.DASHBOARD -> VaultDashboardSection(
                    smsCount = smsCount,
                    callCount = callCount,
                    savedCount = savedCount,
                    hasSmsPerm = viewModel.hasSmsPermission(),
                    hasCallPerm = viewModel.hasCallPermission(),
                    onNavigate = { activeTab = it },
                    onRunFullBackup = { viewModel.runManualFullBackup() }
                )
                VaultTab.SMS -> SmsArchiveScreen(
                    viewModel = viewModel,
                    onRequestSmsPermissions = onRequestSmsPermissions
                )
                VaultTab.CALLS -> CallLogArchiveScreen(
                    viewModel = viewModel,
                    onRequestCallPermissions = onRequestCallPermissions
                )
                VaultTab.SAVED -> SavedRecordsScreen(viewModel = viewModel)
                VaultTab.BACKUPS -> BackupCenterScreen(
                    viewModel = viewModel,
                    onShareExportedFile = onShareExportedFile,
                    onOpenImportPicker = onOpenImportPicker,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
                VaultTab.SECURITY -> SecuritySettingsScreen(
                    viewModel = viewModel,
                    onLockVault = onLockVault
                )
            }
        }
    }
}

@Composable
private fun VaultDashboardSection(
    smsCount: Int,
    callCount: Int,
    savedCount: Int,
    hasSmsPerm: Boolean,
    hasCallPerm: Boolean,
    onNavigate: (VaultTab) -> Unit,
    onRunFullBackup: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = "SMS Archive",
                    value = smsCount.toString(),
                    subtitle = if (hasSmsPerm) "Permission active" else "Needs consent",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(VaultTab.SMS) }
                )
                MetricTile(
                    title = "Call History",
                    value = callCount.toString(),
                    subtitle = if (hasCallPerm) "Permission active" else "Needs consent",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(VaultTab.CALLS) }
                )
            }
        }

        item {
            DashboardRowCard(
                title = "Saved Records ($savedCount)",
                subtitle = "Create and browse AES-256-GCM encrypted notes and pinned items",
                actionLabel = "Open",
                onClick = { onNavigate(VaultTab.SAVED) }
            )
        }

        item {
            DashboardRowCard(
                title = "Backup and Restore",
                subtitle = "Export encrypted .rfcvault archives or restore from a saved file",
                actionLabel = "Manage",
                onClick = { onNavigate(VaultTab.BACKUPS) }
            )
        }

        item {
            DashboardRowCard(
                title = "Security Settings",
                subtitle = "Configure PIN, biometrics, and automatic inactivity lock",
                actionLabel = "Configure",
                onClick = { onNavigate(VaultTab.SECURITY) }
            )
        }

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
                    text = "100% Offline Device-Only Vault",
                    color = RfcColors.PureWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Zero internet permission. All archived SMS, call history, and saved records stay inside an encrypted local database protected by Android Keystore AES-256-GCM.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onRunFullBackup,
                    colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Run Local Encrypted Snapshot", color = RfcColors.DeepBlack, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .background(RfcColors.CharcoalSurface, RoundedCornerShape(16.dp))
            .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(text = title, color = RfcColors.TextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = RfcColors.TurquoiseBright,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
        Text(text = subtitle, color = RfcColors.MetallicSilver, fontSize = 11.sp)
    }
}

@Composable
private fun DashboardRowCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RfcColors.CharcoalSurface, RoundedCornerShape(14.dp))
            .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = RfcColors.PureWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = RfcColors.TextSecondary, fontSize = 12.sp)
        }
        TextButton(onClick = onClick) {
            Text(actionLabel, color = RfcColors.TurquoiseBright, fontSize = 12.sp)
        }
    }
}
