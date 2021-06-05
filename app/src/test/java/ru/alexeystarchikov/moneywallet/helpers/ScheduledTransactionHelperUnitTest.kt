package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

class ScheduledTransactionHelperUnitTest {
    @Test
    fun isNothingToExecute_false() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.EveryDay
        Assert.assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.repeatCount = 10
        Assert.assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 6
        Assert.assertFalse(scheduledTransaction.isNothingToExecute())
    }

    @Test
    fun isNothingToExecute_true() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.Once
        Assert.assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.EveryDay
        scheduledTransaction.repeatCount = 7
        scheduledTransaction.payedCount = 7
        Assert.assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 10
        Assert.assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.Once
        Assert.assertTrue(scheduledTransaction.isNothingToExecute())
    }
}
