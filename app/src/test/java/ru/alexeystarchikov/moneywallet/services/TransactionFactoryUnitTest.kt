package ru.alexeystarchikov.moneywallet.services

import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TransactionFactory.fromScheduledTransaction
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class TransactionFactoryUnitTest {
    private lateinit var memoProcessor: MemoProcessor
    private val sdf = LocalDateTime.Format {
        dayOfMonth()
        char('/')
        monthNumber()
        char('/')
        year()
        char(' ')
        hour()
        char(':')
        minute()
        char(':')
        second()
    }


    @BeforeEach
    fun setup() {
        memoProcessor = mockk<MemoProcessor> {
            every { processTemplates(any<String>(), any<LocalDateTime>()) } answers { firstArg() }
        }
    }

    @Test
    fun fromScheduledTransaction() {
        val aid = Uuid.new()
        val rid = Uuid.new()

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
        Assertions.assertEquals(sdf.format(currentLocalDateTime()), sdf.format(date))
        Assertions.assertEquals("John Smith", contact)
    }
}
