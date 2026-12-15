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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfcoffice.calculatorvault.ui.theme.RfcColors

@Composable
fun SecuritySettingsScreen(
    viewModel: VaultViewModel,
    onLockVault: () -> Unit
) {
    val biometricEnabled by viewModel.biometricEnabled.collectAsState()
    val autoLockSeconds by viewModel.autoLockSeconds.collectAsState()

    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pinMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RfcColors.CharcoalSurface, RoundedCornerShape(16.dp))
                    .border(1.dp, RfcColors.CharcoalBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Biometric Unlock",
                        color = RfcColors.PureWhite,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (viewModel.isBiometricSupported) {
                            "Long-press '=' on the calculator to unlock with an enrolled strong biometric."
                        } else {
                            "Biometric hardware unavailable or not enrolled on this device."
                        },
                        color = RfcColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = biometricEnabled,
                    enabled = viewModel.isBiometricSupported,
                    onCheckedChange = { viewModel.toggleBiometric(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = RfcColors.Turquoise)
                )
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
                    text = "Automatic Inactivity Lock",
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "Vault automatically locks immediately when backgrounded or after inactivity.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15 to "15s", 60 to "1 min", 300 to "5 min").forEach { (sec, label) ->
                        FilterChip(
                            selected = autoLockSeconds == sec,
                            onClick = { viewModel.setAutoLockSeconds(sec) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RfcColors.Turquoise,
                                selectedLabelColor = RfcColors.DeepBlack
                            )
                        )
                    }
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Change Vault PIN",
                    color = RfcColors.PureWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 12) currentPin = it },
                    label = { Text("Current PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 12) newPin = it },
                    label = { Text("New PIN (4–12 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (pinMessage != null) {
                    Text(pinMessage.orEmpty(), color = RfcColors.ErrorCrimson, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        val err = viewModel.changePin(currentPin, newPin)
                        pinMessage = err
                        if (err == null) {
                            currentPin = ""
                            newPin = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Update Encrypted PIN", color = RfcColors.DeepBlack, fontWeight = FontWeight.SemiBold)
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
                    text = "RFC CALCULATOR VAULT · RFC OFFICE",
                    color = RfcColors.TurquoiseBright,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Text(
                    text = "No internet permission or remote monitoring. Uses AndroidKeyStore AES-256-GCM, salted PBKDF2WithHmacSHA256 PIN hashing, SQLCipher encrypted Room storage, and FLAG_SECURE screen privacy.",
                    color = RfcColors.TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedButton(
                    onClick = onLockVault,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lock Vault & Return to Calculator", color = RfcColors.TurquoiseBright)
                }
            }
        }
    }
}
