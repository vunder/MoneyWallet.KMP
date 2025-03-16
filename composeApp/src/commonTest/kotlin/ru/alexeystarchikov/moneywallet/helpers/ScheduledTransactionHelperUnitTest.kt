package ru.alexeystarchikov.moneywallet.helpers

import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.*

class ScheduledTransactionHelperUnitTest {
    @Test
    fun isNothingToExecute_false() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.EveryDay
        assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.repeatCount = 10
        assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 6
        assertFalse(scheduledTransaction.isNothingToExecute())
    }

    @Test
    fun isNothingToExecute_true() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.Once
        assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.EveryDay
        scheduledTransaction.repeatCount = 7
        scheduledTransaction.payedCount = 7
        assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 10
        assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.Once
        assertTrue(scheduledTransaction.isNothingToExecute())
    }
}
