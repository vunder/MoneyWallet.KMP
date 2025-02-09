package ru.alexeystarchikov.moneywallet.accounts

import androidx.sqlite.db.SimpleSQLiteQuery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.accounts.application.CalculateInterestUseCaseImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.helpers.new
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class CalculateInterestUseCaseImplUnitTest {
    private lateinit var transactionsDaoMock: TransactionDao
    private lateinit var sut: CalculateInterestUseCaseImpl

    @BeforeEach
    fun setup() {
        transactionsDaoMock = mockk<TransactionDao>
        {
            every { sumTransactions(any<SimpleSQLiteQuery>()) } returns BigDecimal.ZERO
        }
        val dbMock = mockk<MoneyWalletDatabaseInternal>
        {
            every { transactionDao } returns transactionsDaoMock
        }

        sut = CalculateInterestUseCaseImpl(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun should_calculate() {
        val x = 10.0 / 365 // 100% annual rate, 10 days
        every { transactionsDaoMock.sumTransactions(any<SimpleSQLiteQuery>()) } returnsMany listOf(
            BigDecimal.TEN,
            BigDecimal.ZERO
        )

        val result = sut.invoke(
            Uuid.new(),
            100.0,
            LocalDate(2024, 1, 1),
            LocalDate(2024, 1, 11)
        )

        coVerify(exactly = 1 + 10) { transactionsDaoMock.sumTransactions(any<SimpleSQLiteQuery>()) }
        Assertions.assertEquals(x * 10, result.toDouble(), 1e-6)
    }

    @Test
    fun should_calculate_with_additional_incomes() {
        val x = 1.0 / 365 // 100% annual rate, 1 day
        every { transactionsDaoMock.sumTransactions(any<SimpleSQLiteQuery>()) } returnsMany listOf(
            BigDecimal.TEN, // balance
            BigDecimal.ZERO, // 1 day
            BigDecimal.ONE, // 2 day
            BigDecimal.TEN // 3 day
        )

        val result = sut.invoke(
            Uuid.new(),
            100.0,
            LocalDate(2024, 1, 1),
            LocalDate(2024, 1, 4)
        )

        val expected =
            x * (10 + 0) + // 1 day
                    x * (10 + 1) + // 2 day
                    x * (10 + 10) // 3 day
        Assertions.assertEquals(expected, result.toDouble(), 1e-6)
    }
}