package ru.alexeystarchikov.moneywallet.accounts

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.accounts.application.GetAccountInterestInfoUseCaseImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class GetAccountInterestInfoUseCaseImplUnitTest {
    private lateinit var scheduleMock: ScheduledTransactionDao
    private lateinit var sut: GetAccountInterestInfoUseCaseImpl

    @BeforeEach
    fun setup() {
        scheduleMock = mockk<ScheduledTransactionDao> {
            every { getAccountInterestSchedule(any<UUID>()) } returns null
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal>()
        coEvery { dbMock.scheduledTransactionDao } returns scheduleMock

        sut = GetAccountInterestInfoUseCaseImpl(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun `should return nulls when no schedule`() {
        every { scheduleMock.getAccountInterestSchedule(any<UUID>()) } returns null

        val result = sut(UUID.randomUUID())

        Assertions.assertNull(result.first)
    }

    @Test
    fun `should return nulls when no schedule for account`() {
        every { scheduleMock.getAccountInterestSchedule(UUID.randomUUID()) } returns ScheduledTransaction(
            isExecuteAutomatically = true
        )

        val result = sut(UUID.randomUUID())

        Assertions.assertNull(result.first)
    }

    @Test
    fun `should return nulls when schedule not executed`() {
        every { scheduleMock.getAccountInterestSchedule(any<UUID>()) } returns ScheduledTransaction(
            isExecuteAutomatically = false
        )

        val result = sut(UUID.randomUUID())

        Assertions.assertNull(result.first)
    }

    @Test
    fun `should return date items`() {
        every { scheduleMock.getAccountInterestSchedule(any<UUID>()) } returns ScheduledTransaction(
            date = Calendar.getInstance(Locale.getDefault()).apply { set(2024, 1, 17, 9, 24) }.time,
            isExecuteAutomatically = true
        )

        val result = sut(UUID.randomUUID())

        Assertions.assertEquals(17, result.first)
        Assertions.assertEquals(9, result.second)
        Assertions.assertEquals(24, result.third)
    }
}