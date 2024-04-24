package ru.alexeystarchikov.moneywallet.domain

import java.math.BigDecimal

sealed interface Amount {
    val text: String
    val value: BigDecimal

    data class IncomeAmount(override val text: String, override val value: BigDecimal) : Amount
    data class ExpenseAmount(override val text: String, override val value: BigDecimal) : Amount
    data class TransferAmount(
        override val text: String,
        override val value: BigDecimal,
        val isIncome: Boolean
    ) : Amount

    data object Unknown : Amount {
        override val text = "<none>"
        override val value: BigDecimal = BigDecimal.ZERO
    }
}
