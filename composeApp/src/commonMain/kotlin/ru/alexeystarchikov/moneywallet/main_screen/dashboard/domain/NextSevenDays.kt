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
 * Only a schedule's nearest occurrence is actionable (pay / skip / postpone); the overdue row is the nearest when present.
 */
object NextSevenDays {
    const val DAYS = 7

    /** [lastScheduledDate]: next pay date from the last non-postpone history record, see [occurrences]. */
    data class Entry(val schedule: ScheduledTransaction, val lastScheduledDate: LocalDateTime?)

    data class Overdue(val scheduleId: Uuid, val date: LocalDateTime, val missed: Int)
    data class Upcoming(val scheduleId: Uuid, val date: LocalDateTime, val isNearest: Boolean)
    data class Plan(val overdue: List<Overdue>, val upcoming: List<Upcoming>)

    fun plan(today: LocalDate, entries: List<Entry>, now: LocalDateTime): Plan {
        val start = today.atTime(0, 0)
        val end = today.plus(DAYS, DateTimeUnit.DAY).atTime(0, 0)
        val overdue = mutableListOf<Overdue>()
        val upcoming = mutableListOf<Upcoming>()
        entries.forEach { (s, lastScheduled) ->
            val dates = if (s.type == ScheduleType.Once) listOf(s.nextPayDate).filter { it < end }
            else s.occurrences(until = end, lastScheduledDate = lastScheduled, now = now)
            val missed = dates.filter { it < start }
            if (missed.isNotEmpty()) overdue.add(Overdue(s.id, missed.first(), missed.size))
            dates.filter { it >= start }.forEachIndexed { i, date ->
                upcoming.add(Upcoming(s.id, date, isNearest = missed.isEmpty() && i == 0))
            }
        }
        return Plan(overdue.sortedBy { it.date }, upcoming.sortedBy { it.date })
    }
}
