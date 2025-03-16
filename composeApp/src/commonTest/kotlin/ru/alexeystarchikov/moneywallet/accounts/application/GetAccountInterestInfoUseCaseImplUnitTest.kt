package ru.alexeystarchikov.moneywallet.accounts.application

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class GetAccountInterestInfoUseCaseImplUnitTest {
    private lateinit var scheduleDaoMock: ScheduledTransactionDao
    private lateinit var sut: GetAccountInterestInfoUseCaseImpl

    @BeforeTest
    fun setup() {
        scheduleDaoMock = mockk {
            coEvery { getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction()
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { scheduledTransactionDao } returns scheduleDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        sut = GetAccountInterestInfoUseCaseImpl(databaseMock)
    }

    @Test
    fun `invoke should call getAccountInterestSchedule`() = runTest {
        val id = Uuid.random()
        sut.invoke(id)

        coVerify { scheduleDaoMock.getAccountInterestSchedule(id) }
    }

    @Test
    fun `should return null results when not isExecuteAutomatically`() = runTest {
        coEvery { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            isExecuteAutomatically = false
        )

        val result = sut.invoke(emptyGuid())

        assertNull(result.first)
        assertNull(result.second)
        assertNull(result.third)
    }

    @Test
    fun `should return day+hour+minute`() = runTest {
        coEvery { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            isExecuteAutomatically = true,
            date = LocalDateTime(2025, 1, 17, 18, 19, 20)
        )

        val result = sut.invoke(emptyGuid())

        assertEquals(17, result.first)
        assertEquals(18, result.second)
        assertEquals(19, result.third)
    }

    @Test
    fun `should return nulls when no schedule`() = runTest {
        coEvery { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns null

        val result = sut(Uuid.random())

        assertNull(result.first)
    }

    @Test
    fun `should return nulls when no schedule for account`() = runTest {
        coEvery { scheduleDaoMock.getAccountInterestSchedule(Uuid.random()) } returns ScheduledTransaction(
            isExecuteAutomatically = true
        )

        val result = sut(Uuid.random())

        assertNull(result.first)
    }

    @Test
    fun `should return nulls when schedule not executed`() = runTest {
        coEvery { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            isExecuteAutomatically = false
        )

        val result = sut(Uuid.random())

        assertNull(result.first)
    }

    @Test
    fun `should return date items`() = runTest {
        coEvery { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            date = LocalDateTime(2024, 1, 17, 9, 24),
            isExecuteAutomatically = true
        )

        val result = sut(Uuid.random())

        assertEquals(17, result.first)
        assertEquals(9, result.second)
        assertEquals(24, result.third)
    }
}