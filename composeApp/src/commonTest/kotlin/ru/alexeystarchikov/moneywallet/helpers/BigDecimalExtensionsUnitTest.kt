package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.*
import com.ionspin.kotlin.bignum.decimal.BigDecimal

class BigDecimalExtensionsUnitTest {
    @Test
    fun `roundBy should strip zeros`() {
        val value = BigDecimal.fromDouble(23.400000001)
        val result = value.roundBy(2)
        assertEquals("23.4", result.toString())
    }

    @Test
    fun `roundBy should round zeros`() {
        val value = BigDecimal.fromDouble(23.423)
        val result = value.roundBy(2)
        assertEquals("23.42", result.toString())
    }

    @Test
    fun `sumBigDecimal should sum all items`() {
        val list = listOf(
            BigDecimal.fromInt(10),
            BigDecimal.fromDouble(5.7),
            BigDecimal.fromInt(-3),
            BigDecimal.fromDouble(0.0),
            BigDecimal.fromDouble(2.5),
        )

        assertEquals(BigDecimal.fromDouble(15.2), list.sumBigDecimal { it })
    }

    @Test
    fun `min should return minimal`() {
        val a = BigDecimal.fromDouble(17.3)
        val b = BigDecimal.fromDouble(17.2)

        assertEquals(b, a.min(b))
        assertEquals(b, b.min(a))
    }

    @Test
    fun `max should return maximal`() {
        val a = BigDecimal.fromDouble(17.3)
        val b = BigDecimal.fromDouble(17.2)

        assertEquals(a, a.max(b))
        assertEquals(a, b.max(a))
    }
}