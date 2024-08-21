package ru.alexeystarchikov.moneywallet.reports.useCases

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.Reports.useCases.backToMonth
import java.time.YearMonth

class YearMonthExtensionsUnitTest {
    @Test
    fun `should return prev year if desired month is ahead`() {
        val now = YearMonth.of(2023, 10)
        val result = now.backToMonth(12)

        Assertions.assertEquals("2022-12", result.toString())
    }

    @Test
    fun `should return current month if desired month is the same as current`() {
        val now = YearMonth.of(2023, 10)
        val result = now.backToMonth(10)

        Assertions.assertEquals("2023-10", result.toString())
    }

    @Test
    fun `should return current year if desired month is behind`() {
        val now = YearMonth.of(2023, 10)
        val result = now.backToMonth(6)

        Assertions.assertEquals("2023-06", result.toString())
    }

    @Test
    fun `should return current Jan for Dec`() {
        val now = YearMonth.of(2023, 12)
        val result = now.backToMonth(1)

        Assertions.assertEquals("2023-01", result.toString())
    }

    @Test
    fun `should return prev Jul for Jun`() {
        val now = YearMonth.of(2023, 6)
        val result = now.backToMonth(7)

        Assertions.assertEquals("2022-07", result.toString())
    }

    @Test
    fun `should return prev Dec for Jan`() {
        val now = YearMonth.of(2023, 1)
        val result = now.backToMonth(12)

        Assertions.assertEquals("2022-12", result.toString())
    }
}
