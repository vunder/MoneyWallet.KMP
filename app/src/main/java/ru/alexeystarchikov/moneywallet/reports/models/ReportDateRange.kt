package ru.alexeystarchikov.moneywallet.reports.models

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import java.util.Calendar
import java.util.Locale

enum class ReportDateRange {
    Months1, PrevMonth, Months3, HalfYear, Year, Custom, AllTheTime;

    fun getDates(dates: Array<LocalDateTime>) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        getDates(calendar, dates)
    }

    fun getDates(date: LocalDateTime, dates: Array<LocalDateTime>) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.timeInMillis = date.toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds()
        getDates(calendar, dates)
    }

    private fun getDates(calendar: Calendar, dates: Array<LocalDateTime>) {
        calendar.resetTime().apply {
            add(Calendar.DATE, 1)
            add(Calendar.MILLISECOND, -1)
        }
        when {
            this == Months1 -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = Instant.fromEpochMilliseconds(calendar.timeInMillis)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
            }
            this == PrevMonth -> {
                calendar.add(Calendar.MONTH, -1)
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = Instant.fromEpochMilliseconds(calendar.timeInMillis)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
            }
            this == Months3 -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = Instant.fromEpochMilliseconds(calendar.timeInMillis)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                calendar.add(Calendar.MONTH, -2)
            }
            this == HalfYear -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = Instant.fromEpochMilliseconds(calendar.timeInMillis)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                calendar.add(Calendar.MONTH, -5)
            }
            this == Year -> {
                calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                dates[1] = Instant.fromEpochMilliseconds(calendar.timeInMillis)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                calendar.add(Calendar.MONTH, -11)
            }
        }
        calendar[Calendar.DAY_OF_MONTH] = 1
        calendar.resetTime()
        dates[0] = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
    }
}
