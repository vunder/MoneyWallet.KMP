package ru.alexeystarchikov.moneywallet.Reports.useCases

import org.junit.Assert
import org.junit.Test
import java.time.YearMonth

class YearMonthExtensionsUnitTest {
    @Test
    fun `should return current year if desired month is ahead`() {
        val now = YearMonth.of(2023, 10)
        val result = now.backToMonth(12)

        Assert.assertEquals("2022-12", result.toString())
    }

    @Test
    fun `should return current month if desired month is the same as current`() {
        val now = YearMonth.of(2023, 10)
        val result = now.backToMonth(10)

        Assert.assertEquals("2023-10", result.toString())
    }

    @Test
    fun `should return previous year if desired month is behind`() {
        val now = YearMonth.of(2023, 10)
        val result = now.backToMonth(6)

        Assert.assertEquals("2023-06", result.toString())
    }

    @Test
    fun `should return current Jan for Dec`() {
        val now = YearMonth.of(2023, 12)
        val result = now.backToMonth(1)

        Assert.assertEquals("2023-01", result.toString())
    }

    @Test
    fun `should return prev Jul for Jun`() {
        val now = YearMonth.of(2023, 6)
        val result = now.backToMonth(7)

        Assert.assertEquals("2022-07", result.toString())
    }

    @Test
    fun `should return prev Dec for Jan`() {
        val now = YearMonth.of(2023, 1)
        val result = now.backToMonth(12)

        Assert.assertEquals("2022-12", result.toString())
    }
}
