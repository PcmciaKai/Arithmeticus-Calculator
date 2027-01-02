package com.vortessence.arithmeticus.ui.math

import com.vortessence.arithmeticus.model.constants.ConstantsDb
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstantFormattingTest {

    @After
    fun tearDown() {
        DecimalMark.comma = false
    }

    @Test
    fun underscoreConstantsRenderWithSubscriptSpan() {
        val qe = formatConstantSymbol("q_e")
        assertEquals("qe", qe.text)
        assertEquals(1, qe.spanStyles.size)
        assertEquals(1, qe.spanStyles[0].start)
        assertEquals(2, qe.spanStyles[0].end)
        assertTrue((qe.spanStyles[0].item.baselineShift?.multiplier ?: 0f) < 0f)

        val kb = formatConstantSymbol("k_B")
        assertEquals("kB", kb.text)
        assertEquals(1, kb.spanStyles[0].start)
        assertEquals(2, kb.spanStyles[0].end)

        val rInf = formatConstantSymbol("R_∞")
        assertEquals("R∞", rInf.text)
        assertEquals(1, rInf.spanStyles[0].start)
        assertEquals(2, rInf.spanStyles[0].end)
    }

    @Test
    fun unicodeSubscriptDigitsNormalizeToStyledSubscripts() {
        for ((raw, expected) in listOf("ε₀" to "ε0", "μ₀" to "μ0", "a₀" to "a0")) {
            val formatted = formatConstantSymbol(raw)
            assertEquals(expected, formatted.text)
            assertEquals(1, formatted.spanStyles.size)
            assertEquals(1, formatted.spanStyles[0].start)
            assertEquals(2, formatted.spanStyles[0].end)
            assertTrue((formatted.spanStyles[0].item.baselineShift?.multiplier ?: 0f) < 0f)
        }
    }

    @Test
    fun plainConstantsHaveNoSpans() {
        for (symbol in listOf("π", "e", "φ", "c", "h", "ħ", "G", "g", "R", "σ", "b", "F", "α")) {
            val formatted = formatConstantSymbol(symbol)
            assertEquals(symbol, formatted.text)
            assertTrue(formatted.spanStyles.isEmpty())
        }
    }

    @Test
    fun allConstantsInDbFormatWithoutUnderscoresOrRawScientificNotation() {
        for (constant in ConstantsDb.items) {
            val symbol = formatConstantSymbol(constant.symbol)
            assertFalse("Unexpected underscore in ${constant.symbol}", '_' in symbol.text)
            assertFalse("Unexpected raw Unicode subscript in ${constant.symbol}", symbol.text.any { it in '\u2080'..'\u2089' })

            val value = formatConstantValue(constant.valueString, constant.unit)
            assertFalse("Raw scientific 'e' left in ${constant.valueString}: ${value.text}", Regex("\\de[-+]?\\d").containsMatchIn(value.text))
        }
    }

    @Test
    fun scientificNotationAndUnitSuperscriptsUseStyledSuperscripts() {
        val qe = formatConstantValue("1.602176634e-19", "C")
        assertEquals("1.602176634×10−19 C", qe.text)
        assertEquals(1, qe.spanStyles.size)
        assertEquals("−19", qe.text.substring(qe.spanStyles[0].start, qe.spanStyles[0].end))
        assertTrue((qe.spanStyles[0].item.baselineShift?.multiplier ?: 0f) > 0f)

        val avogadro = formatConstantValue("6.02214076e23", "mol⁻¹")
        assertEquals("6.02214076×1023 mol−1", avogadro.text)
        assertEquals(listOf("23", "−1"), avogadro.spanStyles.map { avogadro.text.substring(it.start, it.end) })
        assertTrue(avogadro.spanStyles.all { (it.item.baselineShift?.multiplier ?: 0f) > 0f })

        val coulomb = formatConstantValue("8.9875517923e9", "N·m²/C²")
        assertEquals("8.9875517923×109 N·m2/C2", coulomb.text)
        assertEquals(listOf("9", "2", "2"), coulomb.spanStyles.map { coulomb.text.substring(it.start, it.end) })
    }

    @Test
    fun constantValuesRespectDigitGroupingAndDecimalComma() {
        assertEquals("299\u202F792\u202F458 m/s", formatConstantValue("299792458", "m/s", groupDigits = true).text)
        assertEquals("299792458 m/s", formatConstantValue("299792458", "m/s", groupDigits = false).text)

        DecimalMark.comma = true
        assertEquals("1,602176634×10−19 C", formatConstantValue("1.602176634e-19", "C").text)
        assertEquals("10\u202F973\u202F731,568160 m−1", formatConstantValue("10973731.568160", "m⁻¹", groupDigits = true).text)
    }

    @Test
    fun searchableConstantSymbolStripsUnderscoresAndNormalizesSubscripts() {
        assertEquals("qe", searchableConstantSymbol("q_e"))
        assertEquals("kB", searchableConstantSymbol("k_B"))
        assertEquals("ε0", searchableConstantSymbol("ε₀"))
        assertEquals("a0", searchableConstantSymbol("a₀"))
        assertEquals("R∞", searchableConstantSymbol("R_∞"))
    }
}
