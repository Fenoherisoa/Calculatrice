package com.rfcoffice.calculatorvault.ui.calculator

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfcoffice.calculatorvault.ui.theme.RfcColors

private enum class KeyStyle { NUMBER, OPERATOR, UTILITY, EQUALS }

private data class CalcKey(
    val label: String,
    val style: KeyStyle
)

private val CalculatorRows = listOf(
    listOf(
        CalcKey("AC", KeyStyle.UTILITY),
        CalcKey("±", KeyStyle.UTILITY),
        CalcKey("%", KeyStyle.UTILITY),
        CalcKey("÷", KeyStyle.OPERATOR)
    ),
    listOf(
        CalcKey("7", KeyStyle.NUMBER),
        CalcKey("8", KeyStyle.NUMBER),
        CalcKey("9", KeyStyle.NUMBER),
        CalcKey("×", KeyStyle.OPERATOR)
    ),
    listOf(
        CalcKey("4", KeyStyle.NUMBER),
        CalcKey("5", KeyStyle.NUMBER),
        CalcKey("6", KeyStyle.NUMBER),
        CalcKey("−", KeyStyle.OPERATOR)
    ),
    listOf(
        CalcKey("1", KeyStyle.NUMBER),
        CalcKey("2", KeyStyle.NUMBER),
        CalcKey("3", KeyStyle.NUMBER),
        CalcKey("+", KeyStyle.OPERATOR)
    ),
    listOf(
        CalcKey("0", KeyStyle.NUMBER),
        CalcKey(".", KeyStyle.NUMBER),
        CalcKey("⌫", KeyStyle.UTILITY),
        CalcKey("=", KeyStyle.EQUALS)
    )
)

/**
 * Disguised Calculator interface with black, charcoal, metallic gray, white, and turquoise accents.
 * Responsive across tall 20:9 smartphones (e.g. Redmi Note 11 Pro+ 5G) and compact screens.
 * Long-pressing "AC" opens PIN recovery; long-pressing "=" triggers optional biometric unlock.
 */
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    onVaultUnlocked: () -> Unit,
    onRequestBiometricUnlock: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(RfcColors.DeepBlack)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Compute responsive button height so tall 20:9 devices (Redmi Note 11 Pro+ 5G) and compact screens fit cleanly
        val keyHeight: Dp = ((maxHeight * 0.54f) / 5f).coerceIn(58.dp, 84.dp)
        val displayFontSize = if (maxHeight > 700.dp) 56.sp else 46.sp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.history) { line ->
                    Text(
                        text = line,
                        color = RfcColors.MetallicSilver.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = state.expression.ifEmpty { " " },
                    color = RfcColors.MetallicSilver,
                    fontSize = 22.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.displayResult,
                    color = RfcColors.PureWhite,
                    fontSize = displayFontSize,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CalculatorRows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        row.forEach { key ->
                            CalculatorButton(
                                key = key,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(keyHeight),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (key.label == "=") {
                                        viewModel.onEqualsPressed(onVaultUnlocked)
                                    } else {
                                        viewModel.onKeyPressed(key.label)
                                    }
                                },
                                onLongClick = when (key.label) {
                                    "AC" -> {
                                        {
                                            if (state.isPinConfigured) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.openRecoveryDialog()
                                            }
                                        }
                                    }
                                    "=" -> {
                                        {
                                            if (state.isPinConfigured && state.biometricEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRequestBiometricUnlock()
                                            }
                                        }
                                    }
                                    else -> null
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showFirstTimePinSetup) {
        FirstTimePinSetupDialog(
            onComplete = { pin, question, answer, onError ->
                viewModel.completeInitialPinSetup(pin, question, answer, onError)
            }
        )
    }

    if (state.showPinRecoveryDialog) {
        PinRecoveryDialog(
            question = state.recoveryQuestion ?: "Security recovery answer",
            feedback = state.recoveryFeedback,
            onDismiss = { viewModel.dismissRecoveryDialog() },
            onSubmit = { answer, newPin -> viewModel.submitRecoveryReset(answer, newPin) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalculatorButton(
    key: CalcKey,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val containerColor = when (key.style) {
        KeyStyle.NUMBER -> RfcColors.CharcoalSurface
        KeyStyle.UTILITY -> RfcColors.MetallicGray
        KeyStyle.OPERATOR -> RfcColors.TurquoiseMuted
        KeyStyle.EQUALS -> RfcColors.Turquoise
    }
    val contentColor = when (key.style) {
        KeyStyle.NUMBER -> RfcColors.PureWhite
        KeyStyle.UTILITY -> RfcColors.PureWhite
        KeyStyle.OPERATOR -> RfcColors.TurquoiseBright
        KeyStyle.EQUALS -> RfcColors.DeepBlack
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .border(1.dp, RfcColors.CharcoalBorder.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = key.label,
            color = contentColor,
            fontSize = 24.sp,
            fontWeight = if (key.style == KeyStyle.EQUALS) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun FirstTimePinSetupDialog(
    onComplete: (pin: String, question: String, answer: String, onError: (String) -> Unit) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("What is your private recovery keyword?") }
    var answer by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {},
        containerColor = RfcColors.CharcoalSurface,
        title = {
            Text(
                text = "Create Your Private PIN",
                color = RfcColors.PureWhite,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "No default PIN is preset. Enter your chosen 4–12 digit PIN followed by '=' on the calculator to unlock your encrypted archive. Long-press 'AC' anytime for recovery.",
                    color = RfcColors.TextSecondary,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 12) pin = it },
                    label = { Text("Secret PIN (4–12 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 12) confirmPin = it },
                    label = { Text("Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Recovery Question") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = { Text("Recovery Answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = RfcColors.ErrorCrimson,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin != confirmPin) {
                        errorMsg = "PIN entries do not match."
                    } else {
                        onComplete(pin, question, answer) { msg -> errorMsg = msg }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
            ) {
                Text("Save & Start Calculator", color = RfcColors.DeepBlack)
            }
        }
    )
}

@Composable
private fun PinRecoveryDialog(
    question: String,
    feedback: String?,
    onDismiss: () -> Unit,
    onSubmit: (answer: String, newPin: String) -> Unit
) {
    var answer by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RfcColors.CharcoalSurface,
        title = {
            Text(
                text = "PIN Recovery",
                color = RfcColors.PureWhite,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = question, color = RfcColors.TurquoiseBright, fontSize = 13.sp)
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = { Text("Recovery Answer") },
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
                if (feedback != null) {
                    Text(text = feedback, color = RfcColors.ErrorCrimson, fontSize = 12.sp)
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
                onClick = { onSubmit(answer, newPin) },
                colors = ButtonDefaults.buttonColors(containerColor = RfcColors.Turquoise)
            ) {
                Text("Reset PIN", color = RfcColors.DeepBlack)
            }
        }
    )
}
