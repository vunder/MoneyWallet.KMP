package ru.alexeystarchikov.moneywallet.services

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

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
            amount = BigDecimal.fromDouble(123.456)
            categoryId = null
            projectId = pid
            contact = "John Nash"
            memo = "For something {year}"
            isConfirmed = true
        }
        val historyScheduledTransaction =
            HistoryScheduledTransactionFactory.fromScheduledTransaction(
                scheduledTransaction,
                ScheduleEditHistory.Edit,
                false,
                executedId = null
            )
        assertEquals(ScheduleType.EveryFirstBankingDayOfMonth, historyScheduledTransaction!!.type)
        assertEquals(15, historyScheduledTransaction.payedCount.toLong())
        assertEquals(true, historyScheduledTransaction.isGenerateNumber)
        assertEquals(false, historyScheduledTransaction.isExecuteAutomatically)
        assertEquals(date, historyScheduledTransaction.nextPayDate)
        assertEquals(true, historyScheduledTransaction.isWorkingDaysOnly)
        assertEquals(44, historyScheduledTransaction.repeatCount!!.toInt().toLong())
        assertEquals(742, historyScheduledTransaction.repeatPeriod!!.toInt().toLong())
        assertEquals(aid, historyScheduledTransaction.accountId)
        assertEquals(BigDecimal.fromDouble(123.456), historyScheduledTransaction.amount)
        assertEquals(null, historyScheduledTransaction.categoryId)
        assertEquals(pid, historyScheduledTransaction.projectId)
        assertEquals("John Nash", historyScheduledTransaction.contact)
        assertEquals("For something {year}", historyScheduledTransaction.memo)
        assertEquals(true, historyScheduledTransaction.isConfirmed)
    }

    @Test
    fun fromScheduledSplit() {
        val cid = Uuid.new()
        val pid = Uuid.new()

        val scheduledSplit = ScheduledSplit().apply {
            amount = BigDecimal.fromDouble(654.233)
            categoryId = cid
            projectId = pid
            memo = "rrree"
        }
        val (_, _, categoryId, projectId, amount, memo) = HistoryScheduledTransactionFactory.fromScheduledSplit(
            scheduledSplit
        )
        assertEquals(BigDecimal.fromDouble(654.233), amount)
        assertEquals(cid, categoryId)
        assertEquals(pid, projectId)
        assertEquals("rrree", memo)
    }
}
