package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlinx.datetime.LocalDateTime

data class FormattedDate(
    val date: LocalDateTime,
    val text: String
)
