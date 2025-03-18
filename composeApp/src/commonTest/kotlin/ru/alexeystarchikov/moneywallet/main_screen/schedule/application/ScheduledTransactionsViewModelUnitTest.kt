package ru.alexeystarchikov.moneywallet.main_screen.schedule.application

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.uuid.Uuid

class ScheduledTransactionsViewModelUnitTest {
    private lateinit var scheduleDaoMock: ScheduledTransactionDao
    private lateinit var sut: ScheduledTransactionsViewModel

    @BeforeTest
    fun setup() {
        scheduleDaoMock = mockk(relaxed = true)
        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { scheduledTransactionDao } returns scheduleDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        sut = ScheduledTransactionsViewModel(
            databaseMock,
            confirmationsPreferenceAccessor = mockk(relaxed = true),
            transactionPrefsAccessor = mockk(relaxed = true),
            memoProcessor = mockk(relaxed = true),
            overdueCalculator = mockk(relaxed = true)
        )
    }

    @Test
    fun `delete should get item to delete`() = runTest {
        val id = Uuid.random()

        sut.delete(id).join()

        coVerify { scheduleDaoMock.get(id) }
    }

    @Test
    fun `delete should delete schedule and splits`() {
        val schedule = ScheduledTransaction(
            id = Uuid.random()
        )
        val splits = listOf(
            ScheduledSplit(),
            ScheduledSplit()
        )
        coEvery { scheduleDaoMock.get(any<Uuid>()) } returns schedule
        coEvery { scheduleDaoMock.getSplits(any<Uuid>()) } returns splits

        sut.delete(schedule.id)

        coVerify {
            scheduleDaoMock.remove(schedule)
            scheduleDaoMock.removeSplits(schedule.id)
        }
    }

    fun `skip should get item`() = runTest {
        val id = Uuid.random()

        sut.skip(id).join()

        coVerify { scheduleDaoMock.get(id) }
    }
}