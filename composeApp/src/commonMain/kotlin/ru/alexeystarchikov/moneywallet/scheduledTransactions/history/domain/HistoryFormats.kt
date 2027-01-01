package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.models.Currency

/** Texts of dates and amounts of the history page; times have no seconds */
class HistoryFormats(
    shortMonthNames: List<String>,
    val amount: (BigDecimal, Currency) -> String
) {
    private val months = MonthNames(shortMonthNames)
    private val dayMonth = LocalDate.Format {
        day()
        char(' ')
        monthName(months)
    }
    private val fullDate = LocalDate.Format {
        date(dayMonth)
        char(' ')
        year()
    }
    private val time = LocalDateTime.Format {
        hour()
        char(':')
        minute()
    }

    /** E.g. 06 Dec 2026 */
    fun date(date: LocalDate): String = date.format(fullDate)

    /** E.g. 06 Dec, or with the year when it is not [year] */
    fun dateIn(year: Int, date: LocalDate): String = if (date.year == year) date.format(dayMonth) else date(date)

    /** E.g. 06 Dec 2026 10:00 */
    fun dateTime(date: LocalDateTime): String = "${date(date.date)} ${date.format(time)}"

    /** E.g. 06 Dec, 10:00 */
    fun shortDateTime(date: LocalDateTime): String = "${date.date.format(dayMonth)}, ${date.format(time)}"
}
