package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class BigDecimalExtensionsUnitTest {
    @Test
    fun `roundBy should strip zeros`() {
        val value = BigDecimal(23.400000001)
        val result = value.roundBy(2)
        Assertions.assertEquals("23.4", result.toString())
    }

    @Test
    fun `roundBy should round zeros`() {
        val value = BigDecimal(23.423)
        val result = value.roundBy(2)
        Assertions.assertEquals("23.42", result.toString())
    }
}