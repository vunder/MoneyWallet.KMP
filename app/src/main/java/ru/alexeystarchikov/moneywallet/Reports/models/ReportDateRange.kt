package ru.alexeystarchikov.moneywallet.Reports.models

import ru.alexeystarchikov.moneywallet.Reports.useCases.GetFiscalYearRangeUseCase
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import java.time.YearMonth
import java.util.*

enum class ReportDateRange {
    Months1, PrevMonth, Months3, HalfYear, Year, FiscalYear, Custom, AllTheTime;

    fun getDates(dates: Array<Date?>) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        getDates(calendar, dates)
    }

    fun getDates(date: Date, dates: Array<Date?>) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = date
        getDates(calendar, dates)
    }

    private fun getDates(calendar: Calendar, dates: Array<Date?>) {
        calendar.resetTime().apply {
            add(Calendar.DATE, 1)
            add(Calendar.MILLISECOND, -1)
        }
        when {
            this == Months1 -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = calendar.time
            }
            this == PrevMonth -> {
                calendar.add(Calendar.MONTH, -1)
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = calendar.time
            }
            this == Months3 -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = calendar.time
                calendar.add(Calendar.MONTH, -2)
            }
            this == HalfYear -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = calendar.time
                calendar.add(Calendar.MONTH, -5)
            }
            this == Year -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = calendar.time
                calendar.add(Calendar.MONTH, -11)
            }
            this == FiscalYear -> {
                GetFiscalYearRangeUseCase().invoke(YearMonth.of(calendar[Calendar.YEAR], calendar[Calendar.MONTH] + 1), dates)
                return
            }
        }
        calendar[Calendar.DAY_OF_MONTH] = 1
        calendar.resetTime()
        dates[0] = calendar.time
    }
}
