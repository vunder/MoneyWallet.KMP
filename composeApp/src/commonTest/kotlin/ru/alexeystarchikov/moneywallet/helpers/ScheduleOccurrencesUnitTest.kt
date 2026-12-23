package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleOccurrencesUnitTest {
    private val now = LocalDateTime(2026, 6, 1, 0, 0)
    private fun d(m: Int, day: Int) = LocalDateTime(2026, m, day, 0, 0)

    private fun schedule(type: ScheduleType, start: LocalDateTime, repeatCount: Int? = null, payedCount: Int = 0, businessDays: Boolean = false) =
        ScheduledTransaction().apply {
            this.type = type
            date = start
            nextPayDate = start
            this.repeatCount = repeatCount
            this.payedCount = payedCount
            isBusinessDaysOnly = businessDays
        }

    @Test
    fun dailyOccurrencesBeforeEndDate() {
        val result = schedule(ScheduleType.EveryDay, d(6, 1)).occurrences(until = d(6, 5), now = now)
        assertEquals(listOf(d(6, 1), d(6, 2), d(6, 3), d(6, 4)), result)
    }

    @Test
    fun weeklyOccurrencesBeforeEndDate() {
        val result = schedule(ScheduleType.EveryWeek, d(6, 1)).occurrences(until = d(6, 20), now = now)
        assertEquals(listOf(d(6, 1), d(6, 8), d(6, 15)), result)
    }

    @Test
    fun monthlyOccurrencesBeforeEndDate() {
        val result = schedule(ScheduleType.EveryMonth, d(6, 10)).occurrences(until = d(9, 1), now = now)
        assertEquals(listOf(d(6, 10), d(7, 10), d(8, 10)), result)
    }

    @Test
    fun repeatCountEndsTheSeriesInsideTheRange() {
        val result = schedule(ScheduleType.EveryDay, d(6, 1), repeatCount = 5, payedCount = 3).occurrences(until = d(7, 1), now = now)
        assertEquals(listOf(d(6, 1), d(6, 2)), result)
    }

    @Test
    fun businessDaysOnlySkipsWeekends() {
        // 2026-06-05 is a Friday
        val result = schedule(ScheduleType.EveryDay, d(6, 5), businessDays = true).occurrences(until = d(6, 10), now = now)
        assertEquals(listOf(d(6, 5), d(6, 8), d(6, 9)), result)
    }

    @Test
    fun lastHistoryDateDrivesTheSecondOccurrence() {
        val result = schedule(ScheduleType.EveryDay, d(6, 3)).occurrences(until = d(6, 8), lastScheduledDate = d(6, 5), now = now)
        assertEquals(listOf(d(6, 3), d(6, 6), d(6, 7)), result)
    }

    @Test
    fun stopsWhenTheNextDateDoesNotMove() {
        val result = schedule(ScheduleType.None, d(6, 1)).occurrences(until = d(7, 1), now = now)
        assertEquals(true, result.size <= 3)
    }

    @Test
    fun scheduleIsNotMutated() {
        val s = schedule(ScheduleType.EveryDay, d(6, 1), repeatCount = 10)
        s.occurrences(until = d(6, 5), now = now)
        assertEquals(d(6, 1), s.nextPayDate)
        assertEquals(0, s.payedCount)
    }
}
