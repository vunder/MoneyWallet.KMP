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
        val aid = UUID.randomUUID()
        val rid = UUID.randomUUID()

        val scheduledTransaction = ScheduledTransaction().apply {
            accountId = aid
            amount = BigDecimal.valueOf(345.765)
            receiverId = rid
            projectId = null
            memo = "some notes"
            contact = "John Smith"
        }
        val (_, receiverId, date, accountId, amount, _, projectId, _, _, memo, contact) = fromScheduledTransaction(scheduledTransaction, null, null)
        Assert.assertEquals(aid, accountId)
        Assert.assertEquals(BigDecimal.valueOf(345.765), amount)
        Assert.assertNotNull(receiverId)
        Assert.assertEquals(rid, receiverId)
        Assert.assertNull(projectId)
        Assert.assertNull(projectId)
        Assert.assertEquals("some notes", memo)
        Assert.assertEquals(Calendar.getInstance().time.toString(), date.toString())
        Assert.assertEquals("John Smith", contact)
    }
}
