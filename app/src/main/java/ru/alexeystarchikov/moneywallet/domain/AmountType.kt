package ru.alexeystarchikov.moneywallet.domain

sealed interface Amount {
    val text: String

    data class IncomeAmount(override val text: String) : Amount
    data class ExpenseAmount(override val text: String) : Amount
    data class TransferAmount(override val text: String, val isIncome: Boolean) : Amount
    data object Unknown : Amount {
        override val text = "<none>"
    }
}
