package ru.alexeystarchikov.moneywallet.accounts.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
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
        scheduleDaoMock = mock {
            everySuspend { getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction()
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { scheduledTransactionDao } returns scheduleDaoMock
        }

        sut = GetAccountInterestInfoUseCaseImpl(databaseMock)
    }

    @Test
    fun `invoke should call getAccountInterestSchedule`() = runTest {
        val id = Uuid.random()
        sut.invoke(id)

        verifySuspend { scheduleDaoMock.getAccountInterestSchedule(id) }
    }

    @Test
    fun `should return null results when not isExecuteAutomatically`() = runTest {
        everySuspend { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            isExecuteAutomatically = false
        )

        val result = sut.invoke(emptyGuid())

        assertNull(result.day)
        assertNull(result.hour)
        assertNull(result.minute)
    }

    @Test
    fun `should return day+hour+minute`() = runTest {
        everySuspend { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            isExecuteAutomatically = true,
            date = LocalDateTime(2025, 1, 17, 18, 19, 20)
        )

        val result = sut.invoke(emptyGuid())

        assertEquals(17, result.day)
        assertEquals(18, result.hour)
        assertEquals(19, result.minute)
    }

    @Test
    fun `should return nulls when no schedule`() = runTest {
        everySuspend { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns null

        val result = sut(Uuid.random())

        assertNull(result.day)
    }

    @Test
    fun `should return nulls when no schedule for account`() = runTest {
        everySuspend { scheduleDaoMock.getAccountInterestSchedule(Uuid.random()) } returns ScheduledTransaction(
            isExecuteAutomatically = true
        )

        val result = sut(Uuid.random())

        assertNull(result.day)
    }

    @Test
    fun `should return nulls when schedule not executed`() = runTest {
        everySuspend { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            isExecuteAutomatically = false
        )

        val result = sut(Uuid.random())

        assertNull(result.day)
    }

    @Test
    fun `should return date items`() = runTest {
        everySuspend { scheduleDaoMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            date = LocalDateTime(2024, 1, 17, 9, 24),
            isExecuteAutomatically = true
        )

        val result = sut(Uuid.random())

        assertEquals(17, result.day)
        assertEquals(9, result.hour)
        assertEquals(24, result.minute)
    }
}