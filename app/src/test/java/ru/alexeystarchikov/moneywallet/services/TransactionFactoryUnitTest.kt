package ru.alexeystarchikov.moneywallet.services

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TransactionFactory.fromScheduledTransaction
import java.math.BigDecimal
import java.util.*

class TransactionFactoryUnitTest {
    @Test
    fun fromScheduledTransaction() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.accountId = 17
        scheduledTransaction.amount = BigDecimal.valueOf(345.765)
        scheduledTransaction.receiverId = 5
        scheduledTransaction.projectId = null
        scheduledTransaction.memo = "some notes"
        scheduledTransaction.contact = "John Smith"
        val (_, receiverId, date, accountId, amount, _, projectId, _, _, memo, contact) = fromScheduledTransaction(scheduledTransaction, null, null)
        Assert.assertEquals(17, accountId.toLong())
        Assert.assertEquals(BigDecimal.valueOf(345.765), amount)
        Assert.assertNotNull(receiverId)
        Assert.assertEquals(5, receiverId!!.toInt().toLong())
        Assert.assertNull(projectId)
        Assert.assertNull(projectId)
        Assert.assertEquals("some notes", memo)
        Assert.assertEquals(Calendar.getInstance().time.toString(), date.toString())
        Assert.assertEquals("John Smith", contact)
    }
}
