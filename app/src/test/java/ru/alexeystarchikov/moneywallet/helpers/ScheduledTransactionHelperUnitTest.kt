package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
class ScheduledTransactionHelperUnitTest {
    @Test
    fun isNothingToExecute_false() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.EveryDay
        Assertions.assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.repeatCount = 10
        Assertions.assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 6
        Assertions.assertFalse(scheduledTransaction.isNothingToExecute())
    }

    @Test
    fun isNothingToExecute_true() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.Once
        Assertions.assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.EveryDay
        scheduledTransaction.repeatCount = 7
        scheduledTransaction.payedCount = 7
        Assertions.assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 10
        Assertions.assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.Once
        Assertions.assertTrue(scheduledTransaction.isNothingToExecute())
    }
}
