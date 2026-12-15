package com.rfcoffice.calculatorvault.ui.calculator

import androidx.lifecycle.ViewModel
import com.rfcoffice.calculatorvault.domain.CalculatorEngine
import com.rfcoffice.calculatorvault.security.PinSecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CalculatorUiState(
    val expression: String = "",
    val displayResult: String = "0",
    val history: List<String> = emptyList(),
    val isPinConfigured: Boolean = false,
    val showFirstTimePinSetup: Boolean = false,
    val showPinRecoveryDialog: Boolean = false,
    val recoveryQuestion: String? = null,
    val recoveryFeedback: String? = null,
    val biometricEnabled: Boolean = false
)

class CalculatorViewModel(
    private val pinSecurityManager: PinSecurityManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CalculatorUiState(
            isPinConfigured = pinSecurityManager.isPinConfigured(),
            showFirstTimePinSetup = !pinSecurityManager.isPinConfigured(),
            recoveryQuestion = pinSecurityManager.getRecoveryQuestion(),
            biometricEnabled = pinSecurityManager.isBiometricEnabled()
        )
    )
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    fun refreshSecurityFlags() {
        _uiState.update {
            it.copy(
                isPinConfigured = pinSecurityManager.isPinConfigured(),
                recoveryQuestion = pinSecurityManager.getRecoveryQuestion(),
                biometricEnabled = pinSecurityManager.isBiometricEnabled()
            )
        }
    }

    fun onKeyPressed(symbol: String) {
        when (symbol) {
            "AC" -> _uiState.update { it.copy(expression = "", displayResult = "0") }
            "⌫" -> _uiState.update { state ->
                val next = if (state.expression.isNotEmpty()) state.expression.dropLast(1) else ""
                val preview = evaluatePreview(next)
                state.copy(expression = next, displayResult = preview)
            }
            "±" -> _uiState.update { state ->
                val expr = state.expression
                val next = when {
                    expr.isEmpty() -> "-"
                    expr.startsWith("-") -> expr.drop(1)
                    else -> "-$expr"
                }
                state.copy(expression = next, displayResult = evaluatePreview(next))
            }
            else -> _uiState.update { state ->
                val next = state.expression + symbol
                state.copy(expression = next, displayResult = evaluatePreview(next))
            }
        }
    }

    fun onEqualsPressed(onVaultUnlocked: () -> Unit) {
        val currentExpr = _uiState.value.expression.trim()
        if (CalculatorEngine.isPurePinCandidate(currentExpr) && pinSecurityManager.isPinConfigured()) {
            when (pinSecurityManager.verifyPin(currentExpr)) {
                is PinSecurityManager.VerificationResult.Success -> {
                    _uiState.update { it.copy(expression = "", displayResult = "0") }
                    onVaultUnlocked()
                    return
                }
                is PinSecurityManager.VerificationResult.Invalid,
                is PinSecurityManager.VerificationResult.LockedOut -> {
                    _uiState.update { it.copy(displayResult = currentExpr) }
                    return
                }
                is PinSecurityManager.VerificationResult.NotConfigured -> Unit
            }
        }

        when (val result = CalculatorEngine.evaluate(currentExpr)) {
            is CalculatorEngine.EvalResult.Value -> {
                _uiState.update { state ->
                    val entry = if (currentExpr.isNotBlank()) "$currentExpr = ${result.formatted}" else null
                    val updatedHistory = if (entry != null) {
                        (listOf(entry) + state.history).take(12)
                    } else {
                        state.history
                    }
                    state.copy(
                        expression = result.formatted,
                        displayResult = result.formatted,
                        history = updatedHistory
                    )
                }
            }
            is CalculatorEngine.EvalResult.Error -> {
                _uiState.update { it.copy(displayResult = result.message) }
            }
        }
    }

    fun completeInitialPinSetup(
        pin: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
        onError: (String) -> Unit
    ) {
        try {
            pinSecurityManager.configurePinAndRecovery(pin, recoveryQuestion, recoveryAnswer)
            _uiState.update {
                it.copy(
                    isPinConfigured = true,
                    showFirstTimePinSetup = false,
                    recoveryQuestion = recoveryQuestion.trim()
                )
            }
        } catch (t: Throwable) {
            onError(t.message ?: "Invalid PIN configuration.")
        }
    }

    fun openRecoveryDialog() {
        _uiState.update {
            it.copy(
                showPinRecoveryDialog = true,
                recoveryQuestion = pinSecurityManager.getRecoveryQuestion(),
                recoveryFeedback = null
            )
        }
    }

    fun dismissRecoveryDialog() {
        _uiState.update { it.copy(showPinRecoveryDialog = false, recoveryFeedback = null) }
    }

    fun submitRecoveryReset(answer: String, newPin: String) {
        if (newPin.length !in 4..12 || !newPin.all { it.isDigit() }) {
            _uiState.update { it.copy(recoveryFeedback = "New PIN must be 4–12 digits.") }
            return
        }
        val ok = pinSecurityManager.verifyRecoveryAndResetPin(answer, newPin)
        if (ok) {
            _uiState.update {
                it.copy(
                    showPinRecoveryDialog = false,
                    recoveryFeedback = null,
                    expression = "",
                    displayResult = "0"
                )
            }
        } else {
            _uiState.update { it.copy(recoveryFeedback = "Recovery answer does not match.") }
        }
    }

    private fun evaluatePreview(expr: String): String {
        if (expr.isBlank()) return "0"
        if (CalculatorEngine.isPurePinCandidate(expr)) return expr
        return when (val eval = CalculatorEngine.evaluate(expr)) {
            is CalculatorEngine.EvalResult.Value -> eval.formatted
            is CalculatorEngine.EvalResult.Error -> expr
        }
    }
}
