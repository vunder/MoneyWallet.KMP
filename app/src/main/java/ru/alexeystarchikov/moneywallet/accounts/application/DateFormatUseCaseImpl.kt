package ru.alexeystarchikov.moneywallet.accounts.application

import android.content.Context
import android.text.format.DateFormat
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import java.time.ZoneId
import java.util.Date

class DateFormatUseCaseImpl(
    context: Context
): DateFormatUseCase {
    private val _dateFormat = DateFormat.getDateFormat(context)

    override fun invoke(date: Date): FormattedDate {
        val localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
            .atStartOfDay()
            .toLocalDate()

        return FormattedDate(date = localDate, text = _dateFormat.format(date))
    }
}
