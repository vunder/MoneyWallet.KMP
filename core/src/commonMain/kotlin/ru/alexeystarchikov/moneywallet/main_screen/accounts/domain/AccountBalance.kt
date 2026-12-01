package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble

data class AccountBalance(val value: BigDecimal, val text: String) {
    val isNegative: Boolean = value < BigDecimal.ZERO && value.abs().toDouble() > 1e-6

    companion object {
        val ZERO = AccountBalance(BigDecimal.ZERO, "$0.00")
    }
}
