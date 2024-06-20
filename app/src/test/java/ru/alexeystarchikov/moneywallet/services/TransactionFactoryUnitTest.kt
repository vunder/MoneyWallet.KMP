package ru.alexeystarchikov.moneywallet.services

import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TransactionFactory.fromScheduledTransaction
import java.math.BigDecimal
import java.util.Calendar
import java.util.Date
import java.util.UUID

class TransactionFactoryUnitTest {
    private lateinit var memoProcessor: MemoProcessor

    @BeforeEach
    fun setup() {
        memoProcessor = mockk<MemoProcessor> {
            every { processTemplates(any<String>(), any<Date>()) } answers { firstArg() }
        }
    }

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
        val (_, receiverId, date, accountId, amount, _, projectId, _, _, memo, contact) = fromScheduledTransaction(
            scheduledTransaction,
            null,
            memoProcessor
        )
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
