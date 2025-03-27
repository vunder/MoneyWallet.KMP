package ru.alexeystarchikov.moneywallet.services

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.uuid.Uuid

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


    @BeforeTest
    fun setup() {
        memoProcessor = mock<MemoProcessor> {
            everySuspend {
                processTemplates(any<String>(), any<LocalDateTime>())
            } calls { (input: String, _: LocalDateTime) -> input }
        }
    }

    @Test
    fun fromScheduledTransaction() = runTest {
        val aid = Uuid.new()
        val rid = Uuid.new()

        val scheduledTransaction = ScheduledTransaction().apply {
            accountId = aid
            amount = BigDecimal.fromDouble(345.765)
            receiverId = rid
            projectId = null
            memo = "some notes"
            contact = "John Smith"
        }
        val (_, receiverId, date, accountId, amount, _, projectId, _, _, memo, contact) = TransactionFactory.fromScheduledTransaction(
            scheduledTransaction,
            null,
            memoProcessor
        )

        assertEquals(aid, accountId)
        assertEquals(BigDecimal.fromDouble(345.765), amount)
        assertNotNull(receiverId)
        assertEquals(rid, receiverId)
        assertNull(projectId)
        assertNull(projectId)
        assertEquals("some notes", memo)
        assertEquals(sdf.format(currentLocalDateTime()), sdf.format(date))
        assertEquals("John Smith", contact)
    }
}
