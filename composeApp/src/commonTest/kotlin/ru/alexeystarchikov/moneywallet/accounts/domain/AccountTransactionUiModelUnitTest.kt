package ru.alexeystarchikov.moneywallet.accounts.domain

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class AccountTransactionUiModelUnitTest {
    private lateinit var yearProviderMock: (LocalDateTime) -> Int
    private lateinit var dateProviderMock: (LocalDateTime) -> String
    private lateinit var timeProviderMock: (LocalDateTime) -> String

    @BeforeTest
    fun setup() {
        yearProviderMock = mock<(LocalDateTime) -> Int>()
        every { yearProviderMock(any<LocalDateTime>()) } returns 0

        dateProviderMock = mock<(LocalDateTime) -> String>()
        every { dateProviderMock(any<LocalDateTime>()) } returns ""

        timeProviderMock = mock<(LocalDateTime) -> String>(MockMode.autofill)
        every { timeProviderMock(any<LocalDateTime>()) } returns ""
    }

    @Test
    fun `DataUiModel_from year`() {
        AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                transaction = Transaction(date = LocalDateTime(1234, 1, 1, 1, 1)),
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null
        )

        verify { yearProviderMock(any()) }
    }

    @Test
    fun `DataUiModel_from with memo when hasMemo=true`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                transaction = Transaction(memo = "foo"),
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasMemo = true
        )

        assertEquals("foo", result.memo)
    }

    @Test
    fun `DataUiModel_from with null memo when hasMemo=false`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                transaction = Transaction(memo = "foo"),
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasMemo = false
        )

        assertNull(result.memo)
    }

    @Test
    fun `DataUiModel_from with receiver when hasReceiver=true`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                receiverName = "some receiver",
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasReceiver = true
        )

        assertEquals("some receiver", result.receiverName)
    }

    @Test
    fun `DataUiModel_from with null receiver when hasReceiver=false`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                receiverName = "foo",
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasReceiver = false
        )

        assertNull(result.receiverName)
    }

    @Test
    fun `DataUiModel_from with project when hasProject=true`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                projectName = "some project",
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasProject = true
        )

        assertEquals("some project", result.projectName)
    }

    @Test
    fun `DataUiModel_from with null project when hasProject=false`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                projectName = "foo",
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasProject = false
        )

        assertNull(result.projectName)
    }

    @Test
    fun `DataUiModel_from with tags when hasTags=true`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                tags = "1|2|3",
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasTags = true
        )

        assertContentEquals(listOf("1", "2", "3"), result.tags)
    }

    @Test
    fun `DataUiModel_from with null tags when hasTags=false`() {
        val result = AccountTransactionUiModel.DataUiModel.from(
            details = TransactionDetails(
                tags = "1|2|3",
                currencyId = Uuid.random(),
                currency = Currency.UNKNOWN
            ),
            yearProvider = yearProviderMock,
            dateProvider = dateProviderMock,
            timeProvider = timeProviderMock,
            balance = null,
            hasTags = false
        )

        assertNull(result.tags)
    }
}