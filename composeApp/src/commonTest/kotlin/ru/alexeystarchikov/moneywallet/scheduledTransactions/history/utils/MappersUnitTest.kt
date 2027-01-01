package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryFormats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class MappersUnitTest {
    private val formats = HistoryFormats(
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    ) { amount: BigDecimal, _ -> amount.toStringExpanded() }

    private fun details(
        processed: LocalDateTime = LocalDateTime(2026, 10, 7, 10, 0, 42),
        type: ScheduleType = ScheduleType.EveryMonth,
        repeatCount: Int? = null,
        payedCount: Int = 0,
        executedId: Uuid? = null
    ) = ScheduleHistoryDetails(
        schedule = HistoryScheduledTransaction(
            editMode = ScheduleEditHistory.Execute,
            processingDate = processed,
            executedTransactionId = executedId,
            memo = "Rent {day}",
            type = type,
            repeatCount = repeatCount,
            payedCount = payedCount,
            nextPayDate = LocalDate(2026, 11, 5).atTime(0, 0)
        ),
        account = Account.UNKNOWN,
        receiver = null,
        category = null,
        project = null,
        currencyId = emptyGuid(),
        currency = Currency.UNKNOWN,
        hasSplits = false,
        splits = emptyList(),
        otherTransaction = null,
        otherAccount = null,
        tags = emptyList()
    )

    @Test
    fun `time has no seconds and the year is separate`() {
        val item = details().toUiModel(formats)

        assertEquals("07 Oct, 10:00", item.processingDateText)
        assertEquals(2026, item.year)
        assertEquals("05 Nov 2026", item.nextPayDateText)
    }

    @Test
    fun `first entry has no planned date`() {
        val item = details().toUiModel(formats)

        assertNull(item.plannedDateText)
        assertNull(item.dueText)
        assertNull(item.postponedFromText)
    }

    @Test
    fun `dates of the year of the entry have no year`() {
        val item = details().copy(
            plannedDate = LocalDate(2026, 10, 5).atTime(1, 1),
            dueDate = LocalDate(2025, 12, 28).atTime(1, 1)
        ).toUiModel(formats)

        assertEquals("05 Oct 2026", item.plannedDateText)
        assertEquals("05 Oct", item.dueText)
        assertEquals("28 Dec 2025", item.postponedFromText)
        assertEquals("05 Nov", item.postponedToText)
    }

    @Test
    fun `category and project have their full names`() {
        val item = details().copy(
            category = Category(name = "Cafe", fullName = "Food:Cafe"),
            project = Project(name = "Kitchen", fullName = "Home:Kitchen")
        ).toUiModel(formats)

        assertEquals("Food:Cafe" to "Home:Kitchen", item.categoryName to item.projectName)
    }

    @Test
    fun `memo is kept as entered`() {
        assertEquals("Rent {day}", details().toUiModel(formats).memo)
    }

    @Test
    fun `transaction is deleted only when there was one`() {
        val never = details().toUiModel(formats)
        val deleted = details(executedId = Uuid.random()).toUiModel(formats)
        val existing = details(executedId = Uuid.random()).copy(hasTransaction = true).toUiModel(formats)

        assertEquals(listOf(false, true, false), listOf(never, deleted, existing).map { it.isTransactionDeleted })
        assertEquals(listOf(false, false, true), listOf(never, deleted, existing).map { it.hasTransaction })
    }

    @Test
    fun `series is finished after its last payment or the only one`() {
        assertFalse(details(repeatCount = 4, payedCount = 3).toUiModel(formats).isSeriesFinished)
        assertTrue(details(repeatCount = 4, payedCount = 4).toUiModel(formats).isSeriesFinished)
        assertTrue(details(type = ScheduleType.Once).toUiModel(formats).isSeriesFinished)
    }
}
