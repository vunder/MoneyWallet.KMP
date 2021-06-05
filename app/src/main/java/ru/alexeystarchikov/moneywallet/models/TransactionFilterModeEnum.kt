package ru.alexeystarchikov.moneywallet.models

enum class TransactionFilterModeEnum {
    None, NotConfirmedOnly, ConfirmedOnly, ExcludeTransfers, Incomes, Expenses;

    val isNone: Boolean
        get() = this == None
    val isNotNone: Boolean
        get() = this != None
}
