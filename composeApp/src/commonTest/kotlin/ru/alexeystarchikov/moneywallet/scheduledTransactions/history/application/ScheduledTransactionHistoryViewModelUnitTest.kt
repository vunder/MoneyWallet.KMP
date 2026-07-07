package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.uuid.Uuid

class ScheduledTransactionHistoryViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var historyScheduledTransactionDaoMock: HistoryScheduledTransactionDao
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var platformMock: Platform
    private lateinit var transactionPreferencesMock: TransactionPreferenceAccessor

    private lateinit var sut: ScheduledTransactionHistoryViewModel

    @BeforeTest
    fun setup() {
        savedStateHandleMock = SavedStateHandle()
        historyScheduledTransactionDaoMock = mock()
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { historyScheduledTransactionDao } returns historyScheduledTransactionDaoMock
        }
        memoProcessorMock = mock()
        platformMock = mock()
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
}
