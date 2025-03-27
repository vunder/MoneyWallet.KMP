package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal

data class AccountBalance(val value: BigDecimal, val text: String) {
    companion object {
        val ZERO = AccountBalance(BigDecimal.ZERO, "$0.00")
    }
}
