package ru.alexeystarchikov.moneywallet.helpers

import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LastOccurrenceTest {
    private fun schedule(repeatCount: Int?, payedCount: Int, type: ScheduleType = ScheduleType.EveryMonth) =
        ScheduledTransaction(type = type, repeatCount = repeatCount, payedCount = payedCount)

    @Test
    fun lastRepetitionIsLast() = assertTrue(schedule(repeatCount = 3, payedCount = 2).isLastOccurrence())

    @Test
    fun earlierRepetitionIsNotLast() = assertFalse(schedule(repeatCount = 3, payedCount = 1).isLastOccurrence())

    @Test
    fun singleRepetitionIsLast() = assertTrue(schedule(repeatCount = 1, payedCount = 0).isLastOccurrence())

    @Test
    fun endlessSeriesIsNeverLast() = assertFalse(schedule(repeatCount = null, payedCount = 100).isLastOccurrence())

    @Test
    fun finishedSeriesIsNotLast() = assertFalse(schedule(repeatCount = 3, payedCount = 3).isLastOccurrence())

    @Test
    fun remainingOccurrencesOfLimitedSeries() = assertEquals(2, schedule(repeatCount = 3, payedCount = 1).remainingOccurrences())

    @Test
    fun endlessSeriesHasNoRemainingLimit() = assertNull(schedule(repeatCount = null, payedCount = 1).remainingOccurrences())

    @Test
    fun skippingLastOccurrenceEndsSeries() = assertTrue(skipEndsSeries(remainingOccurrences = 1, skipCount = 1))

    @Test
    fun skippingPastRemainingEndsSeries() = assertTrue(skipEndsSeries(remainingOccurrences = 2, skipCount = 3))

    @Test
    fun skippingFewerThanRemainingKeepsSeries() = assertFalse(skipEndsSeries(remainingOccurrences = 3, skipCount = 2))

    @Test
    fun skippingEndlessSeriesNeverEndsIt() = assertFalse(skipEndsSeries(remainingOccurrences = null, skipCount = 99))

    @Test
    fun oneTimeScheduleIsNotASeries() = assertFalse(schedule(repeatCount = null, payedCount = 0, type = ScheduleType.Once).isLastOccurrence())
}
