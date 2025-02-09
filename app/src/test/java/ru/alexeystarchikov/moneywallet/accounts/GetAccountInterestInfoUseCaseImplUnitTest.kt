package ru.alexeystarchikov.moneywallet.accounts

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.accounts.application.GetAccountInterestInfoUseCaseImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class GetAccountInterestInfoUseCaseImplUnitTest {
    private lateinit var scheduleMock: ScheduledTransactionDao
    private lateinit var sut: GetAccountInterestInfoUseCaseImpl

    @BeforeEach
    fun setup() {
        scheduleMock = mockk<ScheduledTransactionDao> {
            every { getAccountInterestSchedule(any<Uuid>()) } returns null
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal>()
        coEvery { dbMock.scheduledTransactionDao } returns scheduleMock

        sut = GetAccountInterestInfoUseCaseImpl(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun `should return nulls when no schedule`() {
        every { scheduleMock.getAccountInterestSchedule(any<Uuid>()) } returns null

        val result = sut(Uuid.new())

        Assertions.assertNull(result.first)
    }

    @Test
    fun `should return nulls when no schedule for account`() {
        every { scheduleMock.getAccountInterestSchedule(Uuid.new()) } returns ScheduledTransaction(
            isExecuteAutomatically = true
        )

        val result = sut(Uuid.new())

        Assertions.assertNull(result.first)
    }

    @Test
    fun `should return nulls when schedule not executed`() {
        every { scheduleMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            isExecuteAutomatically = false
        )

        val result = sut(Uuid.new())

        Assertions.assertNull(result.first)
    }

    @Test
    fun `should return date items`() {
        every { scheduleMock.getAccountInterestSchedule(any<Uuid>()) } returns ScheduledTransaction(
            date = LocalDateTime(2024, 1, 17, 9, 24),
            isExecuteAutomatically = true
        )

        val result = sut(Uuid.new())

        Assertions.assertEquals(17, result.first)
        Assertions.assertEquals(9, result.second)
        Assertions.assertEquals(24, result.third)
    }
}