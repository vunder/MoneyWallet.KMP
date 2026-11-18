package ru.alexeystarchikov.moneywallet.transaction_edit.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ParseDecimalUnitTest {
    private fun assertParses(expected: String, input: String) =
        assertEquals(0, BigDecimal.parseString(expected).compareTo(parseDecimal(input)!!), "input: $input")

    @Test
    fun `parses both decimal separators and drops grouping`() {
        assertParses("1234.5", "1,234.5")
        assertParses("1234.5", "1 234,5")
        assertParses("1234.5", "1.234,5")
        assertParses("1234.5", "1234.5")
        assertParses("0.0001234", "0,0001234")
        assertParses("1234.5", "1 234,5")
    }

    @Test
    fun `keeps all digits exactly`() {
        assertParses("0.12345678901234567890", "0.12345678901234567890")
    }

    @Test
    fun `rejects empty and garbage`() {
        assertNull(parseDecimal(""))
        assertNull(parseDecimal("  "))
        assertNull(parseDecimal("abc"))
        assertNull(parseDecimal("1.2.x"))
        assertNull(parseDecimal("4,1.1"))
    }
}
