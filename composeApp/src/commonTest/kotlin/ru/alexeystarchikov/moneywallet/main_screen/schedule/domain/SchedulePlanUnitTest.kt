package ru.alexeystarchikov.moneywallet.main_screen.schedule.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDays
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.SchedulePlan.Group
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class SchedulePlanUnitTest {
    // Tuesday; the week is 14-20 December, as in the mockups of #211
    private val today = LocalDate(2026, 12, 15)
    private fun d(month: Int, day: Int, year: Int = 2026) = LocalDateTime(year, month, day, 0, 0)

    private fun schedule(
        type: ScheduleType,
        next: LocalDateTime,
        repeatCount: Int? = null,
        businessDays: Boolean = false
    ) = ScheduledTransaction(
        id = Uuid.random(),
        type = type,
        date = next,
        nextPayDate = next,
        repeatCount = repeatCount,
        isBusinessDaysOnly = businessDays
    )

    private fun plan(vararg schedules: ScheduledTransaction, today: LocalDate = this.today) =
        SchedulePlan.plan(today, firstDayOfWeek = 1, schedules.map { NextSevenDays.Entry(it, lastScheduledDate = null) })

    @Test
    fun weeklyRepeatsUntilTheEndOfTheMonth() {
        val rows = plan(schedule(ScheduleType.EveryWeek, d(12, 17)))

        assertEquals(listOf(d(12, 17), d(12, 24), d(12, 31)), rows.map { it.date })
        assertEquals(listOf(Group.ThisWeek, Group.ThisMonth, Group.ThisMonth), rows.map { it.group })
        assertEquals(listOf(true, false, false), rows.map { it.isNearest })
        assertTrue(rows.all { it.isThisMonth })
    }

    @Test
    fun repeatsStopAtTheEndOfTheSeries() {
        val rows = plan(schedule(ScheduleType.EveryWeek, d(12, 17), repeatCount = 2))

        assertEquals(listOf(d(12, 17), d(12, 24)), rows.map { it.date })
    }

    @Test
    fun repeatsSkipTheWeekendWhenOnlyBusinessDaysAreAllowed() {
        val rows = plan(schedule(ScheduleType.EveryDay, d(12, 24), repeatCount = 4, businessDays = true))

        assertEquals(listOf(d(12, 24), d(12, 25), d(12, 28), d(12, 29)), rows.map { it.date })
    }

    @Test
    fun weekThatRunsIntoTheNextMonthShowsItsRepeatsButTheyAreNotThisMonth() {
        // Tuesday; the week is 28 December - 3 January
        val rows = plan(schedule(ScheduleType.EveryDay, d(12, 30)), today = LocalDate(2026, 12, 29))

        assertEquals(
            listOf(d(12, 30), d(12, 31), d(1, 1, 2027), d(1, 2, 2027), d(1, 3, 2027)),
            rows.map { it.date }
        )
        assertTrue(rows.all { it.group == Group.ThisWeek })
        assertEquals(listOf(true, true, false, false, false), rows.map { it.isThisMonth })
    }

    @Test
    fun severalMissedOccurrencesAreOneOverdueRow() {
        val rows = plan(schedule(ScheduleType.EveryWeek, d(12, 1)))

        val overdue = rows.single { it.group == Group.Expired }
        assertEquals(d(12, 1), overdue.date)
        assertEquals(2, overdue.occurrences)
        assertTrue(overdue.isNearest)
        assertEquals(listOf(d(12, 15), d(12, 22), d(12, 29)), (rows - overdue).map { it.date })
        assertTrue((rows - overdue).none { it.isNearest })
    }

    @Test
    fun nextMonthAndLaterShowOnlyTheNextOccurrence() {
        val rows = plan(
            schedule(ScheduleType.EveryDay, d(2, 2, 2027)),
            schedule(ScheduleType.EveryWeek, d(1, 11, 2027))
        )

        assertEquals(listOf(d(1, 11, 2027), d(2, 2, 2027)), rows.map { it.date })
        assertEquals(listOf(Group.NextMonth, Group.Later), rows.map { it.group })
        assertTrue(rows.all { it.isNearest && !it.isThisMonth })
    }

    /** [schedule] of which the next payment was moved to [to] */
    private fun postponed(schedule: ScheduledTransaction, to: LocalDateTime, today: LocalDate = this.today) =
        SchedulePlan.plan(
            today,
            firstDayOfWeek = 1,
            listOf(NextSevenDays.Entry(schedule.copy(nextPayDate = to), lastScheduledDate = schedule.nextPayDate))
        )

    @Test
    fun paymentPostponedToTheNextMonthKeepsTheRepeatsOfThisMonth() {
        val rows = postponed(schedule(ScheduleType.EveryWeek, d(12, 17)), to = d(1, 5, 2027))

        assertEquals(listOf(d(12, 24) to false, d(12, 31) to false, d(1, 5, 2027) to true), rows.map { it.date to it.isNearest })
    }

    @Test
    fun onlyThePostponedPaymentIsNearestWhenLaterOnesAreMissed() {
        val rows = postponed(schedule(ScheduleType.EveryWeek, d(12, 3)), to = d(12, 28))

        assertEquals(
            listOf(d(12, 10) to false, d(12, 17) to false, d(12, 24) to false, d(12, 28) to true, d(12, 31) to false),
            rows.map { it.date to it.isNearest }
        )
        assertEquals(Group.Expired, rows.first().group)
    }

    @Test
    fun nextOccurrenceGoesBeforeARepeatOnTheSameDay() {
        val weekly = schedule(ScheduleType.EveryWeek, d(12, 24))
        val once = schedule(ScheduleType.Once, d(12, 31))

        assertEquals(listOf(weekly.id, once.id, weekly.id), plan(weekly, once).map { it.scheduleId })
    }
}
