package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlinx.datetime.LocalDateTime

interface DateFormatUseCase {
    operator fun invoke(date: LocalDateTime): FormattedDate
}
