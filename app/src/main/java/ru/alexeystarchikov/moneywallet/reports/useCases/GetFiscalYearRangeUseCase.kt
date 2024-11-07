package ru.alexeystarchikov.moneywallet.reports.useCases

import android.util.Log
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.backToMonth
import java.util.Locale

/**
 * Get fiscal year date range from the current date
 * https://en.wikipedia.org/wiki/Fiscal_year
 * https://web.archive.org/web/20180608013724/https://www.cia.gov/library/publications/the-world-factbook/fields/2080.html
 * https://web.archive.org/web/20200430054150/https://www.cia.gov/library/publications/the-world-factbook/fields/228.html
 */
class GetFiscalYearRangeUseCase {
    operator fun invoke(
        now: LocalDate,
        dates: Array<LocalDateTime>,
        locale: Locale = Locale.getDefault()
    ) {
        val firstOfJan = LocalDate(now.year, 1, 1)
        val country = locale.country.ifBlank {
            val tag = locale.toLanguageTag()
            if (tag.contains('-'))
                tag.substringAfter('-')
            else
                tag.takeLast(2)
        }
        val startMonth = when (country.uppercase()) {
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

            "CN", "China" -> firstOfJan

            "CR", "Costa Rica" ->
                // October
                now.backToMonth(10)

            "HR", "Croatia" -> firstOfJan
            "EG", "Egypt" ->
                // July
                now.backToMonth(7)

            "ET", "Ethiopia" -> {
                // 8 July
                val s = now.backToMonth(7).let { LocalDate(it.year, it.month, 8) }
                dates[0] = s.atTime(0, 0)
                dates[1] = s.plus(1, DateTimeUnit.YEAR).atTime(0, 0)
                return
            }

            "FR", "France" -> firstOfJan
            "DE", "Germany" -> firstOfJan
            "GR", "Greece" -> firstOfJan
            "HK", "Hong Kong" ->
                // April
                now.backToMonth(4)

            "IN", "India" ->
                // April
                now.backToMonth(4)

            "ID", "Indonesia" -> firstOfJan
            "IQ", "Iran" -> {
                // 21 March
                val s = now.backToMonth(3).let { LocalDate(it.year, it.month, 21) }
                dates[0] = s.atTime(0, 0)
                dates[1] = s.plus(1, DateTimeUnit.YEAR).atTime(0, 0)
                return
            }

            "IL", "Israel" -> firstOfJan
            "IT", "Italy" -> firstOfJan
            "JP", "Japan" ->
                // April
                now.backToMonth(4)

            "KE", "Kenya" ->
                // July
                now.backToMonth(7)

            "MX", "Mexico" -> firstOfJan
            "MD", "Moldova" -> firstOfJan
            "NP", "Nepal" -> {
                // 16 July
                val s = now.backToMonth(7).let { LocalDate(it.year, it.month, 16) }
                dates[0] = s.atTime(0, 0)
                dates[1] = s.plus(1, DateTimeUnit.YEAR).atTime(0, 0)
                return
            }

            "NL", "Netherlands" -> firstOfJan
            "NZ", "New Zeland" ->
                // July
                now.backToMonth(7)

            "NO", "Norway" -> firstOfJan
            "PK", "Pakistan" ->
                // July
                now.backToMonth(7)

            "PT", "Portugal" -> firstOfJan
            "QA", "Qatar" -> firstOfJan
            "IE", "Republic of Ireland" -> firstOfJan
            "RO", "Romania" -> firstOfJan
            "RU", "Russia" -> firstOfJan
            "SG", "Singapore" ->
                // April
                now.backToMonth(4)

            "ZA", "South Africa" ->
                // April
                now.backToMonth(4)

            "KR", "South Korea" -> firstOfJan
            "ES", "Spain" -> firstOfJan
            "SE", "Sweden" -> firstOfJan
            "CH", "Switzerland" -> firstOfJan
            "TW", "Taiwan" -> firstOfJan
            "TH", "Thailand" ->
                // October
                now.backToMonth(10)

            "TR", "Turkey" -> firstOfJan
            "AE", "United Arab Emirates" -> firstOfJan
            "GB", "United Kingdom" ->
                // April
                now.backToMonth(4)

            "US", "United States" ->
                // October
                now.backToMonth(10)

            else -> {
                Log.w("reports", "Could not get fiscal year range for locale $locale")
                firstOfJan
            }
        }

        val endMonth = startMonth.plus(1, DateTimeUnit.YEAR)

        dates[0] = LocalDateTime(startMonth.year, startMonth.monthNumber, 1, 0, 0)
        dates[1] = LocalDateTime(endMonth.year, endMonth.monthNumber, 1, 0, 0)
    }
}
