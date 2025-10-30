package ru.alexeystarchikov.moneywallet.accounts.application

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate

class DateFormatUseCaseImpl : DateFormatUseCase {
    private val _dateFormat = LocalDate.Formats.ISO

    override fun invoke(date: LocalDateTime): FormattedDate {
        return FormattedDate(date = date, text = _dateFormat.format(date.date))
    }
}
