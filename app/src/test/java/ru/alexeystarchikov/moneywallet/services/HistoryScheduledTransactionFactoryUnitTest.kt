package ru.alexeystarchikov.moneywallet.services

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledSplit
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledTransaction
import java.math.BigDecimal
import java.time.Instant
import java.util.*

class HistoryScheduledTransactionFactoryUnitTest {
    @Test
    fun fromScheduledTransaction() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.EveryFirstBankingDayOfMonth
        scheduledTransaction.payedCount = 15
        scheduledTransaction.isGenerateNumber = true
        scheduledTransaction.isExecuteAutomatically = false
        val date = Date.from(Instant.now())
        scheduledTransaction.nextPayDate = date
        scheduledTransaction.isBusinessDaysOnly = true
        scheduledTransaction.repeatCount = 44
        scheduledTransaction.repeatPeriod = 742
        scheduledTransaction.accountId = 23
        scheduledTransaction.amount = BigDecimal.valueOf(123.456)
        scheduledTransaction.categoryId = null
        scheduledTransaction.projectId = 7
        scheduledTransaction.contact = "John Nash"
        scheduledTransaction.memo = "For something {year}"
        scheduledTransaction.isConfirmed = true
        val historyScheduledTransaction = fromScheduledTransaction(scheduledTransaction, ScheduleEditHistory.Edit)
        Assert.assertEquals(ScheduleType.EveryFirstBankingDayOfMonth, historyScheduledTransaction!!.type)
        Assert.assertEquals(15, historyScheduledTransaction.payedCount.toLong())
        Assert.assertEquals(true, historyScheduledTransaction.isGenerateNumber)
        Assert.assertEquals(false, historyScheduledTransaction.isExecuteAutomatically)
        Assert.assertEquals(date, historyScheduledTransaction.nextPayDate)
        Assert.assertEquals(true, historyScheduledTransaction.isWorkingDaysOnly)
        Assert.assertEquals(44, historyScheduledTransaction.repeatCount!!.toInt().toLong())
        Assert.assertEquals(742, historyScheduledTransaction.repeatPeriod!!.toInt().toLong())
        Assert.assertEquals(23, historyScheduledTransaction.accountId.toLong())
        Assert.assertEquals(BigDecimal.valueOf(123.456), historyScheduledTransaction.amount)
        Assert.assertEquals(null, historyScheduledTransaction.categoryId)
        Assert.assertEquals(7, historyScheduledTransaction.projectId!!.toInt().toLong())
        Assert.assertEquals("John Nash", historyScheduledTransaction.contact)
        Assert.assertEquals("For something {year}", historyScheduledTransaction.memo)
        Assert.assertEquals(true, historyScheduledTransaction.isConfirmed)
    }

    @Test
    fun fromScheduledSplit() {
        val scheduledSplit = ScheduledSplit()
        scheduledSplit.amount = BigDecimal.valueOf(654.233)
        scheduledSplit.categoryId = 17
        scheduledSplit.projectId = 4
        scheduledSplit.memo = "rrree"
        val (_, _, categoryId, projectId, amount, memo) = fromScheduledSplit(scheduledSplit)
        Assert.assertEquals(BigDecimal.valueOf(654.233), amount)
        Assert.assertEquals(17, categoryId!!.toInt().toLong())
        Assert.assertEquals(4, projectId!!.toInt().toLong())
        Assert.assertEquals("rrree", memo)
    }
}
