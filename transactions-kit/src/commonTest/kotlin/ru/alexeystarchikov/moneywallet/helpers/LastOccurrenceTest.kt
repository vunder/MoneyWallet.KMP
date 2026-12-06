package ru.alexeystarchikov.moneywallet.helpers

import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.Test
import kotlin.test.assertFalse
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
    fun oneTimeScheduleIsNotASeries() = assertFalse(schedule(repeatCount = null, payedCount = 0, type = ScheduleType.Once).isLastOccurrence())
}
