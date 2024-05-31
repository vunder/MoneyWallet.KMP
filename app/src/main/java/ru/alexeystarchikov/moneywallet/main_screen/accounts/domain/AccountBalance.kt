package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import java.math.BigDecimal

data class AccountBalance(val value: BigDecimal, val text: String, val currencyCode: String = "") {
    companion object {
        val ZERO = AccountBalance(BigDecimal.ZERO, "$0.00", "USD")
    }
}
