package com.rfcoffice.calculatorvault

import com.rfcoffice.calculatorvault.domain.CalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun evaluatesOperatorPrecedenceCorrectly() {
        val result = CalculatorEngine.evaluate("12+4×3−2")
        assertEquals(CalculatorEngine.EvalResult.Value("22"), result)
    }

    @Test
    fun handlesDivisionByZeroSafely() {
        val result = CalculatorEngine.evaluate("45÷0")
        assertTrue(result is CalculatorEngine.EvalResult.Error)
    }

    @Test
    fun evaluatesDecimalsAndPercentages() {
        val result = CalculatorEngine.evaluate("200×15%")
        assertEquals(CalculatorEngine.EvalResult.Value("30"), result)
    }

    @Test
    fun detectsPurePinCandidates() {
        assertTrue(CalculatorEngine.isPurePinCandidate("2026"))
        assertFalse(CalculatorEngine.isPurePinCandidate("20+26"))
        assertFalse(CalculatorEngine.isPurePinCandidate("12"))
    }
}
