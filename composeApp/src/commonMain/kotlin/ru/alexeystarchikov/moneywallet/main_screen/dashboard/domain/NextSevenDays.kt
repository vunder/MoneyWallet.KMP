package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.occurrences
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.uuid.Uuid

/**
 * Next 7 days widget (#86): every occurrence from today to today+6, plus overdue schedules.
 * Overdue: one row per schedule (its first missed date) with the number of missed occurrences.
 * Only a schedule's nearest occurrence, its next pay date, is actionable (pay / skip / postpone).
 */
object NextSevenDays {
    const val DAYS = 7

    /** [lastScheduledDate]: next pay date from the last non-postpone history record, see [occurrences]. */
    data class Entry(val schedule: ScheduledTransaction, val lastScheduledDate: LocalDateTime?)

    /** [isNearest]: false when the next payment was postponed after the missed ones, so it has to be executed first. */
    data class Overdue(val scheduleId: Uuid, val date: LocalDateTime, val missed: Int, val isNearest: Boolean)
    data class Upcoming(val scheduleId: Uuid, val date: LocalDateTime, val isNearest: Boolean)
    data class Plan(val overdue: List<Overdue>, val upcoming: List<Upcoming>)

    /** [until]: the first day after the range, 7 days from [today] by default. */
    fun plan(
        today: LocalDate,
        entries: List<Entry>,
        now: LocalDateTime,
        until: LocalDate = today.plus(DAYS, DateTimeUnit.DAY)
    ): Plan {
        val start = today.atTime(0, 0)
        val end = until.atTime(0, 0)
        val overdue = mutableListOf<Overdue>()
        val upcoming = mutableListOf<Upcoming>()
        entries.forEach { (s, lastScheduled) ->
            val dates = if (s.type == ScheduleType.Once) listOf(s.nextPayDate).filter { it < end }
            else s
                // The next payment may be postponed after the later ones, and out of the range
                .occurrences(until = maxOf(end, s.nextPayDate.date.plus(1, DateTimeUnit.DAY).atTime(0, 0)), lastScheduled, now)
                .filter { it < end }
            val isNextInRange = s.nextPayDate < end
            val missed = dates.filter { it < start }
            if (missed.isNotEmpty())
                overdue.add(Overdue(s.id, missed.first(), missed.size, isNearest = s.nextPayDate < start))
            dates.forEachIndexed { i, date ->
                if (date >= start) upcoming.add(Upcoming(s.id, date, isNearest = isNextInRange && i == 0))
            }
        }
        return Plan(overdue.sortedBy { it.date }, upcoming.sortedBy { it.date })
    }
}
