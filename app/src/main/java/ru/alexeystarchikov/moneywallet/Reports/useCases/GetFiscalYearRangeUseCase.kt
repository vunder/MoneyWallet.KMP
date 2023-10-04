package ru.alexeystarchikov.moneywallet.Reports.useCases

import com.kizitonwose.calendar.core.atStartOfMonth
import java.time.YearMonth
import java.util.Date

class GetFiscalYearRangeUseCase {
    operator fun invoke(now: YearMonth, dates: Array<Date?>) {
        val startMonth = YearMonth.of(now.year, 1)
        val endMonth = startMonth.plusMonths(11)
//        val startMonth = when (Locale.getDefault().country.lowercase()) {
//            "Australia" -> YearMonth.now()
//            "Austria" -> YearMonth.now()
//        }
        dates[0] = startMonth.atStartOfMonth().toStartDate()
        dates[1] = endMonth.atEndOfMonth().toEndDate()
    }
}
