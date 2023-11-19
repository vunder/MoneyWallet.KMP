package ru.alexeystarchikov.moneywallet.budgets.domain

enum class AmountLeft {
    Unknown,
    SpendOverdraft,
    Left,
    OverEarned,
    NotEarned
}
