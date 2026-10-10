package ru.alexeystarchikov.moneywallet.accounts.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class SetAccountInterestInfoUseCaseImplUnitTest {
    private lateinit var scheduledDaoMock: ScheduledTransactionDao
    private lateinit var sut: SetAccountInterestInfoUseCaseImpl
    private val accountId = Uuid.new()

    @BeforeTest
    fun setup() {
        scheduledDaoMock = mock(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { scheduledTransactionDao } returns scheduledDaoMock
            every { historyScheduledTransactionDao } returns mock<HistoryScheduledTransactionDao>(MockMode.autofill)
        }
        sut = SetAccountInterestInfoUseCaseImpl(databaseMock)
    }

    @Test
    fun `should return false and add nothing when no schedule and day is zero`() = runTest {
        everySuspend { scheduledDaoMock.getAccountInterestSchedule(accountId) } returns null

        val result = sut(accountId, 0, 10, 0)

        assertFalse(result)
        verifySuspend(VerifyMode.not) { scheduledDaoMock.add(any<ScheduledTransaction>()) }
    }

    @Test
    fun `should create interest schedule when no schedule exists`() = runTest {
        everySuspend { scheduledDaoMock.getAccountInterestSchedule(accountId) } returns null

        val result = sut(accountId, 15, 10, 30)

        assertTrue(result)
        verifySuspend {
            scheduledDaoMock.add(matches<ScheduledTransaction> {
                it.accountId == accountId &&
                        it.type == ScheduleType.AccountInterest &&
                        it.isExecuteAutomatically &&
                        it.date.day == 15 &&
                        it.date.hour == 10 &&
                        it.date.minute == 30
            })
        }
    }

    @Test
    fun `should disable automatic execution when day is zero and schedule exists`() = runTest {
        val schedule = ScheduledTransaction(
            id = Uuid.new(),
            accountId = accountId,
            date = LocalDateTime(2026, 10, 15, 10, 30),
            nextPayDate = LocalDateTime(2026, 10, 15, 10, 30),
            type = ScheduleType.AccountInterest,
            isExecuteAutomatically = true
        )
        everySuspend { scheduledDaoMock.getAccountInterestSchedule(accountId) } returns schedule

        val result = sut(accountId, 0, 10, 30)

        assertTrue(result)
        assertFalse(schedule.isExecuteAutomatically)
        verifySuspend { scheduledDaoMock.update(schedule) }
    }

    @Test
    fun `should not update schedule when date and automatic execution are unchanged`() = runTest {
        val schedule = ScheduledTransaction(
            id = Uuid.new(),
            accountId = accountId,
            date = LocalDateTime(2026, 10, 15, 10, 30),
            nextPayDate = LocalDateTime(2026, 10, 15, 10, 30),
            type = ScheduleType.AccountInterest,
            isExecuteAutomatically = true
        )
        everySuspend { scheduledDaoMock.getAccountInterestSchedule(accountId) } returns schedule

        val result = sut(accountId, 15, 10, 30)

        assertFalse(result)
        verifySuspend(VerifyMode.not) { scheduledDaoMock.update(any<ScheduledTransaction>()) }
    }

    @Test
    fun `should move schedule to new day and time and reset payed count`() = runTest {
        val schedule = ScheduledTransaction(
            id = Uuid.new(),
            accountId = accountId,
            date = LocalDateTime(2026, 10, 15, 10, 30),
            nextPayDate = LocalDateTime(2026, 10, 15, 10, 30),
            type = ScheduleType.AccountInterest,
            isExecuteAutomatically = true,
            payedCount = 3
        )
        everySuspend { scheduledDaoMock.getAccountInterestSchedule(accountId) } returns schedule

        val result = sut(accountId, 20, 9, 0)

        assertTrue(result)
        assertEquals(20, schedule.date.day)
        assertEquals(9, schedule.date.hour)
        assertEquals(0, schedule.date.minute)
        assertEquals(0, schedule.payedCount)
        verifySuspend { scheduledDaoMock.update(schedule) }
    }
}
