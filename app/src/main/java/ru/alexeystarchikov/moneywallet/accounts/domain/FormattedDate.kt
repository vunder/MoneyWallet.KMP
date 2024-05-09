package ru.alexeystarchikov.moneywallet.accounts.domain

import java.time.LocalDate

data class FormattedDate(
    val date: LocalDate,
    val text: String
)
