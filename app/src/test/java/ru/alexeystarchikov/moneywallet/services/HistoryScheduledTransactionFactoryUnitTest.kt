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
        val aid = UUID.randomUUID()
        val pid = UUID.randomUUID()
        val date = Date.from(Instant.now())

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
        val historyScheduledTransaction = fromScheduledTransaction(scheduledTransaction, ScheduleEditHistory.Edit)
        Assert.assertEquals(ScheduleType.EveryFirstBankingDayOfMonth, historyScheduledTransaction!!.type)
        Assert.assertEquals(15, historyScheduledTransaction.payedCount.toLong())
        Assert.assertEquals(true, historyScheduledTransaction.isGenerateNumber)
        Assert.assertEquals(false, historyScheduledTransaction.isExecuteAutomatically)
        Assert.assertEquals(date, historyScheduledTransaction.nextPayDate)
        Assert.assertEquals(true, historyScheduledTransaction.isWorkingDaysOnly)
        Assert.assertEquals(44, historyScheduledTransaction.repeatCount!!.toInt().toLong())
        Assert.assertEquals(742, historyScheduledTransaction.repeatPeriod!!.toInt().toLong())
        Assert.assertEquals(aid, historyScheduledTransaction.accountId)
        Assert.assertEquals(BigDecimal.valueOf(123.456), historyScheduledTransaction.amount)
        Assert.assertEquals(null, historyScheduledTransaction.categoryId)
        Assert.assertEquals(pid, historyScheduledTransaction.projectId)
        Assert.assertEquals("John Nash", historyScheduledTransaction.contact)
        Assert.assertEquals("For something {year}", historyScheduledTransaction.memo)
        Assert.assertEquals(true, historyScheduledTransaction.isConfirmed)
    }

    @Test
    fun fromScheduledSplit() {
        val cid = UUID.randomUUID()
        val pid = UUID.randomUUID()

        val scheduledSplit = ScheduledSplit().apply {
            amount = BigDecimal.valueOf(654.233)
            categoryId = UUID.fromString(cid.toString())
            projectId = UUID.fromString(pid.toString())
            memo = "rrree"
        }
        val (_, _, categoryId, projectId, amount, memo) = fromScheduledSplit(scheduledSplit)
        Assert.assertEquals(BigDecimal.valueOf(654.233), amount)
        Assert.assertEquals(cid, categoryId)
        Assert.assertEquals(pid, projectId)
        Assert.assertEquals("rrree", memo)
    }
}
