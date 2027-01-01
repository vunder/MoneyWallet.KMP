package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistorySummary
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.SeriesProgress

class ScheduledTransactionHistoryViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var historyScheduledTransactionDaoMock: HistoryScheduledTransactionDao
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var platformMock: Platform
    private lateinit var transactionPreferencesMock: TransactionPreferenceAccessor

    private val scheduleId = Uuid.random()
    private val scheduleDetails = MutableStateFlow<ScheduleDetails?>(null)
    private lateinit var sut: ScheduledTransactionHistoryViewModel

    @BeforeTest
    fun setup() {
        savedStateHandleMock = SavedStateHandle()
        historyScheduledTransactionDaoMock = mock()
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { historyScheduledTransactionDao } returns historyScheduledTransactionDaoMock
            every { scheduledTransactionDao } returns mock {
                every { getScheduleDetails(scheduleId) } returns scheduleDetails
            }
        }
        memoProcessorMock = mock()
        platformMock = mock {
            every { getShortMonthNames() } returns
                listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            every { formatNumber(any(), any()) } returns "65"
        }
        transactionPreferencesMock = mock {
            every { preserveDecimalsFlow } returns flowOf(true)
        }

        sut = ScheduledTransactionHistoryViewModel(
            savedStateHandleMock,
            databaseMock,
            memoProcessorMock,
            platformMock,
            transactionPreferencesMock
        )
    }

    @Test
    fun `getTransactionId should trigger action when with value from database`() = runTest {
        val id = Uuid.new()
        val transactionId = Uuid.new()
        var result: Uuid = Uuid.NIL
        everySuspend { historyScheduledTransactionDaoMock.getTransactionId(id) } returns transactionId

        sut.getTransactionId(id) { result = it }.join()

        assertEquals(transactionId, result)
        verifySuspend { historyScheduledTransactionDaoMock.getTransactionId(id) }
    }

    @Test
    fun `getTransactionId should not action when no value in database`() = runTest {
        val id = Uuid.new()
        var triggered = false
        everySuspend { historyScheduledTransactionDaoMock.getTransactionId(id) } returns null

        sut.getTransactionId(id) { triggered = true }.join()

        assertFalse(triggered)
        verifySuspend { historyScheduledTransactionDaoMock.getTransactionId(id) }
    }

    @Test
    fun `setId should write value into state handle`() {
        val id = Uuid.new()

        sut.setId(id)

        assertEquals(id.asString(), savedStateHandleMock.get<String>("scheduleId"))
    }

    private suspend fun summaryOf(type: ScheduleType, repeatCount: Int?, paid: Int = 0): HistorySummary {
        scheduleDetails.value = ScheduleDetails(
            transaction = ScheduledTransaction(
                id = scheduleId,
                type = type,
                repeatCount = repeatCount,
                payedCount = paid,
                nextPayDate = LocalDateTime(2026, 12, 6, 0, 0)
            ),
            categoryName = "Phone",
            currencyID = Currency.UNKNOWN.id,
            currency = Currency.UNKNOWN
        )
        sut.setId(scheduleId)
        return assertNotNull(sut.summarySource.first().summary)
    }

    @Test
    fun `summary of a series has its progress and the last payment`() = runTest {
        val summary = summaryOf(ScheduleType.EveryMonth, repeatCount = 4, paid = 3)

        assertEquals(SeriesProgress(passed = 3, total = 4), summary.progress)
        assertTrue(summary.schedule.isLastOccurrence)
        assertEquals("06 Dec 2026", summary.schedule.date.dateText)
        assertEquals("Phone", summary.schedule.categoryName)
    }

    @Test
    fun `endless and one-time schedules have no progress`() = runTest {
        assertNull(summaryOf(ScheduleType.EveryMonth, repeatCount = null, paid = 3).progress)
        assertNull(summaryOf(ScheduleType.Once, repeatCount = 1).progress)
    }

    @Test
    fun `deleted schedule has no summary`() = runTest {
        sut.setId(scheduleId)

        assertNull(sut.summarySource.first().summary)
    }
}
