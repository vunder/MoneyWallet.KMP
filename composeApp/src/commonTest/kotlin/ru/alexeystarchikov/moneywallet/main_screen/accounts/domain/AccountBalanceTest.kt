package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccountBalanceTest {

    @Test
    fun negativeBalanceIsNegative() {
        assertTrue(AccountBalance(BigDecimal.fromInt(-10), "-10").isNegative)
    }

    @Test
    fun positiveBalanceIsNotNegative() {
        assertFalse(AccountBalance(BigDecimal.fromInt(10), "10").isNegative)
    }

    @Test
    fun zeroBalanceIsNotNegative() {
        assertFalse(AccountBalance.ZERO.isNegative)
    }

    @Test
    fun negligibleNegativeBalanceIsNotNegative() {
        assertFalse(AccountBalance(BigDecimal.parseString("-0.0000001"), "-0.00").isNegative)
    }
}
