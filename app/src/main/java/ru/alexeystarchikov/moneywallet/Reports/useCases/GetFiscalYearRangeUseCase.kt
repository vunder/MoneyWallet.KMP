package ru.alexeystarchikov.moneywallet.Reports.useCases

import android.util.Log
import com.kizitonwose.calendar.core.atStartOfMonth
import java.time.YearMonth
import java.util.Date
import java.util.Locale

/**
 * Get fiscal year date range from the current date
 * https://en.wikipedia.org/wiki/Fiscal_year
 * https://web.archive.org/web/20180608013724/https://www.cia.gov/library/publications/the-world-factbook/fields/2080.html
 * https://web.archive.org/web/20200430054150/https://www.cia.gov/library/publications/the-world-factbook/fields/228.html
 */
class GetFiscalYearRangeUseCase {
    operator fun invoke(now: YearMonth, dates: Array<Date?>, locale: Locale = Locale.getDefault()) {
        val firstOfJan = YearMonth.of(now.year, 1)
        val startMonth = when (locale.country) {
            "AU", "Australia" ->
                // July
                now.backToMonth(7)

            "AT", "Austria" -> firstOfJan
            "BD", "Bangladesh" ->
                // July
                now.backToMonth(7)

            "BE", "Belgium" -> firstOfJan
            "BR", "Brazil" -> firstOfJan
            "CA", "Canada" ->
                // April
                now.backToMonth(4)

            "CN", "China" ->
                // April
                now.backToMonth(4)

            "CR", "Costa Rica" ->
                // October
                now.backToMonth(10)

            else -> {
                Log.w("reports", "Could not get fiscal year range for locale $locale")
                firstOfJan
            }
        }

        val endMonth = startMonth.plusMonths(11)

        dates[0] = startMonth.atStartOfMonth().toStartDate()
        dates[1] = endMonth.atEndOfMonth().toEndDate()
    }
}
