package ru.alexeystarchikov.moneywallet.services

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class HistoryScheduledTransactionFactoryUnitTest {
    @Test
    fun fromScheduledTransaction() {
        val aid = Uuid.new()
        val pid = Uuid.new()
        val date = currentLocalDateTime()

        val scheduledTransaction = ScheduledTransaction().apply {
            type = ScheduleType.EveryFirstBankingDayOfMonth
            payedCount = 15
            isGenerateNumber = true
            isExecuteAutomatically = false
            nextPayDate = date
            isBusinessDaysOnly = true
            repeatCount = 44
            repeatPeriod = 742
            accountId = aid
            amount = BigDecimal.valueOf(123.456)
            categoryId = null
            projectId = pid
            contact = "John Nash"
            memo = "For something {year}"
            isConfirmed = true
        }
        val historyScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(scheduledTransaction, ScheduleEditHistory.Edit, false, executedId = null)
        Assertions.assertEquals(ScheduleType.EveryFirstBankingDayOfMonth, historyScheduledTransaction!!.type)
        Assertions.assertEquals(15, historyScheduledTransaction.payedCount.toLong())
        Assertions.assertEquals(true, historyScheduledTransaction.isGenerateNumber)
        Assertions.assertEquals(false, historyScheduledTransaction.isExecuteAutomatically)
        Assertions.assertEquals(date, historyScheduledTransaction.nextPayDate)
        Assertions.assertEquals(true, historyScheduledTransaction.isWorkingDaysOnly)
        Assertions.assertEquals(44, historyScheduledTransaction.repeatCount!!.toInt().toLong())
        Assertions.assertEquals(742, historyScheduledTransaction.repeatPeriod!!.toInt().toLong())
        Assertions.assertEquals(aid, historyScheduledTransaction.accountId)
        Assertions.assertEquals(BigDecimal.valueOf(123.456), historyScheduledTransaction.amount)
        Assertions.assertEquals(null, historyScheduledTransaction.categoryId)
        Assertions.assertEquals(pid, historyScheduledTransaction.projectId)
        Assertions.assertEquals("John Nash", historyScheduledTransaction.contact)
        Assertions.assertEquals("For something {year}", historyScheduledTransaction.memo)
        Assertions.assertEquals(true, historyScheduledTransaction.isConfirmed)
    }

    @Test
    fun fromScheduledSplit() {
        val cid = Uuid.new()
        val pid = Uuid.new()

        val scheduledSplit = ScheduledSplit().apply {
            amount = BigDecimal.valueOf(654.233)
            categoryId = cid
            projectId = pid
            memo = "rrree"
        }
        val (_, _, categoryId, projectId, amount, memo) = HistoryScheduledTransactionFactory.fromScheduledSplit(scheduledSplit)
        Assertions.assertEquals(BigDecimal.valueOf(654.233), amount)
        Assertions.assertEquals(cid, categoryId)
        Assertions.assertEquals(pid, projectId)
        Assertions.assertEquals("rrree", memo)
    }
}
