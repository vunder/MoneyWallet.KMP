package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class ScheduleOverdueCalculatorImpl : ScheduleOverdueCalculator {
    override operator fun invoke(today: LocalDate, atDate: LocalDate): ScheduleOverdue {
        val days = ChronoUnit.DAYS.between(today, atDate).toInt()
        val overdueType = when {
            days < -2 -> ScheduleOverdue.Overdue
            days == -2 -> ScheduleOverdue.TheDayBeforeYesterday
            days == -1 -> ScheduleOverdue.Yesterday
            days == 0 -> ScheduleOverdue.Today
            days == 1 -> ScheduleOverdue.Tomorrow
            days == 2 -> ScheduleOverdue.TheDayAfterTomorrow
            else -> ScheduleOverdue.Later
        }
        return overdueType
    }
}