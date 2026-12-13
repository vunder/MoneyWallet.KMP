package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SavingsRateUnitTest {
    private fun bd(s: String) = BigDecimal.parseString(s)

    @Test
    fun positiveRate() = assertEquals(25, SavingsRate.percent(bd("1000"), bd("750")))

    @Test
    fun expenseSignIsIgnored() = assertEquals(25, SavingsRate.percent(bd("1000"), bd("-750")))

    @Test
    fun zeroRateWhenSpentEverything() = assertEquals(0, SavingsRate.percent(bd("1000"), bd("1000")))

    @Test
    fun fullRateWithoutExpense() = assertEquals(100, SavingsRate.percent(bd("1000"), BigDecimal.ZERO))

    @Test
    fun negativeRate() = assertEquals(-50, SavingsRate.percent(bd("1000"), bd("1500")))

    @Test
    fun roundsToWholePercentHalfAwayFromZero() {
        assertEquals(33, SavingsRate.percent(bd("3"), bd("2")))      // 33.33
        assertEquals(67, SavingsRate.percent(bd("3"), bd("1")))      // 66.67
        assertEquals(13, SavingsRate.percent(bd("8"), bd("7")))      // 12.5
        assertEquals(-13, SavingsRate.percent(bd("8"), bd("9")))     // -12.5
    }

    @Test
    fun undefinedWhenIncomeIsZero() = assertNull(SavingsRate.percent(BigDecimal.ZERO, bd("10")))

    @Test
    fun undefinedWhenIncomeIsNegative() = assertNull(SavingsRate.percent(bd("-5"), bd("10")))

    @Test
    fun hugeNegativeRateDoesNotOverflow() {
        val rate = SavingsRate.percent(bd("0.01"), bd("999999999999999"))
        assertEquals(SavingsRate.FLOOR - 1, rate)
    }

    @Test
    fun formatsRegularValues() {
        assertEquals("25%", SavingsRate.format(25))
        assertEquals("0%", SavingsRate.format(0))
        assertEquals("\u2212999%", SavingsRate.format(-999))
        assertEquals("\u221250%", SavingsRate.format(-50))
    }

    @Test
    fun formatsBelowFloor() {
        assertEquals("< \u2212999%", SavingsRate.format(-1000))
        assertEquals("< \u2212999%", SavingsRate.format(SavingsRate.percent(bd("1"), bd("100000"))!!))
    }
}
