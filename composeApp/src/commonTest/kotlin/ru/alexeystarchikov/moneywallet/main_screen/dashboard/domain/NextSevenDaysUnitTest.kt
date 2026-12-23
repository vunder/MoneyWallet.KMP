package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class NextSevenDaysUnitTest {
    // 2026-06-03 is a Wednesday
    private val today = LocalDate(2026, 6, 3)
    private val now = LocalDateTime(2026, 6, 3, 12, 0)
    private fun d(m: Int, day: Int) = LocalDateTime(2026, m, day, 0, 0)

    private fun schedule(type: ScheduleType, next: LocalDateTime, repeatCount: Int? = null, businessDays: Boolean = false) =
        ScheduledTransaction().apply {
            id = Uuid.random()
            this.type = type
            date = next
            nextPayDate = next
            this.repeatCount = repeatCount
            isBusinessDaysOnly = businessDays
        }

    private fun plan(vararg s: ScheduledTransaction) =
        NextSevenDays.plan(today, s.map { NextSevenDays.Entry(it, lastScheduledDate = null) }, now)

    @Test
    fun dailyGivesSevenRowsOnlyFirstIsNearest() {
        val s = schedule(ScheduleType.EveryDay, d(6, 3))
        val p = plan(s)
        assertEquals((3..9).map { d(6, it) }, p.upcoming.map { it.date })
        assertEquals(listOf(true, false, false, false, false, false, false), p.upcoming.map { it.isNearest })
        assertTrue(p.overdue.isEmpty())
    }

    @Test
    fun weeklyAndMonthlyInRange() {
        val weekly = schedule(ScheduleType.EveryWeek, d(6, 4))
        val monthly = schedule(ScheduleType.EveryMonth, d(6, 20))
        val p = plan(weekly, monthly)
        assertEquals(listOf(d(6, 4)), p.upcoming.map { it.date })
        assertEquals(weekly.id, p.upcoming.single().scheduleId)
    }

    @Test
    fun rowsAreSortedByDate() {
        val a = schedule(ScheduleType.EveryWeek, d(6, 8))
        val b = schedule(ScheduleType.EveryDay, d(6, 7))
        assertEquals(listOf(d(6, 7), d(6, 8), d(6, 8), d(6, 9)), plan(a, b).upcoming.map { it.date })
    }

    @Test
    fun repeatCountEndsInsideTheRange() {
        val s = schedule(ScheduleType.EveryDay, d(6, 3), repeatCount = 2)
        assertEquals(listOf(d(6, 3), d(6, 4)), plan(s).upcoming.map { it.date })
    }

    @Test
    fun businessDaysSkipTheWeekend() {
        val s = schedule(ScheduleType.EveryDay, d(6, 5), businessDays = true)
        assertEquals(listOf(d(6, 5), d(6, 8), d(6, 9)), plan(s).upcoming.map { it.date })
    }

    @Test
    fun overdueDailyIsOneRowWithMissedCountAndUpcomingRowsAreReadOnly() {
        val s = schedule(ScheduleType.EveryDay, d(6, 1))
        val p = plan(s)
        assertEquals(1, p.overdue.size)
        assertEquals(2, p.overdue.single().missed)
        assertEquals(d(6, 1), p.overdue.single().date)
        assertEquals((3..9).map { d(6, it) }, p.upcoming.map { it.date })
        assertTrue(p.upcoming.none { it.isNearest })
    }

    @Test
    fun onceIsASingleRow() {
        val s = schedule(ScheduleType.Once, d(6, 5))
        assertEquals(listOf(d(6, 5)), plan(s).upcoming.map { it.date })
    }

    @Test
    fun beyondTheRangeIsNotShown() {
        val s = schedule(ScheduleType.EveryMonth, d(6, 10))
        assertTrue(plan(s).upcoming.isEmpty())
    }
}
