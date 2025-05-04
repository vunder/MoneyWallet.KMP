package ru.alexeystarchikov.moneywallet.accounts.domain

data class AccountInterestParameters(
    val day: Int?,
    val lastDayOfMonth: Boolean?,
    val hour: Int?,
    val minute: Int?
)
