package ru.alexeystarchikov.moneywallet.accounts.application

import android.content.Context
import android.text.format.DateFormat
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import java.time.ZoneId
import java.util.Date

class DateFormatUseCaseImpl(
    context: Context
): DateFormatUseCase {
    private val _dateFormat = DateFormat.getDateFormat(context)

    override fun invoke(date: LocalDateTime): FormattedDate {
        return FormattedDate(date = date, text = _dateFormat.format(date))
    }
}
