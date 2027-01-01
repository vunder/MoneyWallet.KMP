package ru.alexeystarchikov.moneywallet.main_screen.schedule.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.startOfWeek
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDays
import kotlin.uuid.Uuid

/**
 * Rows of the schedule tab (#211): every occurrence until the end of this month, or of this week when it runs into
 * the next month, and only the next occurrence of the schedules that start after that.
 * Missed occurrences of one schedule are one overdue row, as in [NextSevenDays].
 */
object SchedulePlan {
    enum class Group { Expired, ThisWeek, ThisMonth, NextMonth, Later }

    /**
     * [isNearest]: false for a later repeat, which can't be executed, postponed or skipped yet.
     * [occurrences]: more than 1 when an overdue schedule was missed several times.
     * [isThisMonth]: has to be paid by the end of this month, so overdue rows too.
     */
    data class Row(
        val scheduleId: Uuid,
        val date: LocalDateTime,
        val group: Group,
        val isNearest: Boolean,
        val isThisMonth: Boolean,
        val occurrences: Int = 1
    )

    fun plan(today: LocalDate, firstDayOfWeek: Int, entries: List<NextSevenDays.Entry>): List<Row> {
        val weekEnd = today.startOfWeek(firstDayOfWeek).plus(1, DateTimeUnit.WEEK)
        val monthEnd = LocalDate(today.year, today.month, 1).plus(1, DateTimeUnit.MONTH)
        val nextMonthEnd = monthEnd.plus(1, DateTimeUnit.MONTH)

        fun row(scheduleId: Uuid, date: LocalDateTime, isNearest: Boolean, occurrences: Int = 1) = Row(
            scheduleId = scheduleId,
            date = date,
            group = when {
                date.date < today -> Group.Expired
                date.date < weekEnd -> Group.ThisWeek
                date.date < monthEnd -> Group.ThisMonth
                date.date < nextMonthEnd -> Group.NextMonth
                else -> Group.Later
            },
            isNearest = isNearest,
            isThisMonth = date.date < monthEnd,
            occurrences = occurrences
        )

        val plan = NextSevenDays.plan(today, entries, now = today.atTime(0, 0), until = maxOf(weekEnd, monthEnd))
        val rows = plan.overdue.map { row(it.scheduleId, it.date, it.isNearest, occurrences = it.missed) } +
            plan.upcoming.map { row(it.scheduleId, it.date, it.isNearest) }
        val withNearest = rows.filter { it.isNearest }.mapTo(mutableSetOf()) { it.scheduleId }
        val later = entries.map { it.schedule }
            .filter { it.id !in withNearest }
            .map { row(it.id, it.nextPayDate, isNearest = true) }

        return (rows + later).sortedWith(compareBy({ it.group }, { it.date }, { !it.isNearest }))
    }
}
