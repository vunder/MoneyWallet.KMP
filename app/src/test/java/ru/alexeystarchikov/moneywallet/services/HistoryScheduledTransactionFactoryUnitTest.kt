package ru.alexeystarchikov.moneywallet.services

import org.junit.jupiter.api.*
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
        val cid = UUID.randomUUID()
        val pid = UUID.randomUUID()

        val scheduledSplit = ScheduledSplit().apply {
            amount = BigDecimal.valueOf(654.233)
            categoryId = UUID.fromString(cid.toString())
            projectId = UUID.fromString(pid.toString())
            memo = "rrree"
        }
        val (_, _, categoryId, projectId, amount, memo) = fromScheduledSplit(scheduledSplit)
        Assertions.assertEquals(BigDecimal.valueOf(654.233), amount)
        Assertions.assertEquals(cid, categoryId)
        Assertions.assertEquals(pid, projectId)
        Assertions.assertEquals("rrree", memo)
    }
}
