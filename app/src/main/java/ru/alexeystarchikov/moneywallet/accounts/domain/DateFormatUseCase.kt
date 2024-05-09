package ru.alexeystarchikov.moneywallet.accounts.domain

import java.util.Date

interface DateFormatUseCase {
    operator fun invoke(date: Date): FormattedDate
}
