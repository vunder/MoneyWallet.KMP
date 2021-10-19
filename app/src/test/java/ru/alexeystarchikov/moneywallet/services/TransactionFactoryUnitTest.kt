package ru.alexeystarchikov.moneywallet.services

import org.junit.jupiter.api.*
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
        Assertions.assertEquals(aid, accountId)
        Assertions.assertEquals(BigDecimal.valueOf(345.765), amount)
        Assertions.assertNotNull(receiverId)
        Assertions.assertEquals(rid, receiverId)
        Assertions.assertNull(projectId)
        Assertions.assertNull(projectId)
        Assertions.assertEquals("some notes", memo)
        Assertions.assertEquals(Calendar.getInstance().time.toString(), date.toString())
        Assertions.assertEquals("John Smith", contact)
    }
}
