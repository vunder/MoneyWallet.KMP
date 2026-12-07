package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.room3.RoomRawQuery
import androidx.sqlite.SQLiteStatement
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.repeat
import dev.mokkery.answering.returns
import dev.mokkery.answering.sequentially
import dev.mokkery.answering.sequentiallyReturns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNull
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTier
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class CalculateInterestUseCaseImplUnitTest {
    private lateinit var transactionsDaoMock: TransactionDao
    private lateinit var sut: CalculateInterestUseCaseImpl

    @BeforeTest
    fun setup() {
        transactionsDaoMock = mock {
            everySuspend { sumTransactions(any()) } returns BigDecimal.ZERO
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { transactionDao } returns transactionsDaoMock
        }

        sut = CalculateInterestUseCaseImpl(dbMock)
    }

    private fun fixed(rate: Double) = InterestTiers(listOf(InterestTier(0.0, rate)))

    @Test
    fun should_calculate_tiered_interest_marginally() = runTest {
        everySuspend { transactionsDaoMock.sumTransactions(any()) } sequentially {
            returns(BigDecimal.fromInt(759_000)) // balance before
            repeat { returns(BigDecimal.ZERO) }
        }
        val tiers = InterestTiers(
            listOf(InterestTier(0.0, 5.0), InterestTier(100_000.0, 4.0), InterestTier(500_000.0, 2.0))
        )

        val result = sut.invoke(Uuid.new(), tiers, LocalDate(2024, 1, 1), LocalDate(2024, 1, 2))

        assertEquals(26_180.0 / 365, result.interest.toDouble(), 1e-6)
    }

    @Test
    fun should_report_effective_rate_from_average_balance() = runTest {
        // 2 days at 100 and 2 days at 300 -> average 200; 100% annual on both -> effective 100%
        everySuspend { transactionsDaoMock.sumTransactions(any()) } sequentiallyReturns listOf(
            BigDecimal.fromInt(100), BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.fromInt(200), BigDecimal.fromInt(200)
        )

        val result = sut.invoke(Uuid.new(), fixed(100.0), LocalDate(2024, 1, 1), LocalDate(2024, 1, 5))

        assertEquals(200.0, result.averageBalance.toDouble(), 1e-6)
        assertEquals(100.0, result.effectiveRate!!, 1e-6)
    }

    @Test
    fun should_give_no_interest_and_no_effective_rate_for_negative_balance() = runTest {
        everySuspend { transactionsDaoMock.sumTransactions(any()) } sequentially {
            returns(BigDecimal.fromInt(-500))
            repeat { returns(BigDecimal.ZERO) }
        }

        val result = sut.invoke(Uuid.new(), fixed(10.0), LocalDate(2024, 1, 1), LocalDate(2024, 1, 11))

        assertEquals(0.0, result.interest.toDouble())
        assertNull(result.effectiveRate)
    }

    @Test
    fun should_calculate() = runTest {
        val x = 10.0 / 365 // 100% annual rate, 10 days
        everySuspend { transactionsDaoMock.sumTransactions(any()) } sequentially {
            returns(BigDecimal.TEN) // balance before
            repeat { returns(BigDecimal.ZERO) }
        }

        val result = sut.invoke(
            Uuid.new(),
            fixed(100.0),
            LocalDate(2024, 1, 1),
            LocalDate(2024, 1, 11)
        )

        verifySuspend(VerifyMode.exactly(1 + 10)) { transactionsDaoMock.sumTransactions(any()) }
        assertEquals(x * 10, result.interest.toDouble(), 1e-6)
    }

    @Test
    fun should_calculate_with_additional_incomes() = runTest {
        val x = 1.0 / 365 // 100% annual rate, 1 day
        everySuspend { transactionsDaoMock.sumTransactions(any()) } sequentiallyReturns listOf(
            BigDecimal.TEN, // balance
            BigDecimal.ZERO, // 1 day
            BigDecimal.ONE, // 2 day
            BigDecimal.TEN // 3 day
        )

        val result = sut.invoke(
            Uuid.new(),
            fixed(100.0),
            LocalDate(2024, 1, 1),
            LocalDate(2024, 1, 4)
        )

        val expected =
            x * (10 + 0) + // 1 day
                    x * (10 + 1) + // 2 day
                    x * (10 + 10) // 3 day
        assertEquals(expected, result.interest.toDouble(), 1e-6)
    }

    @Test
    fun `should calculate interest`() = runTest {
        everySuspend { transactionsDaoMock.sumTransactions(any()) } sequentially {
            sequentially {
                returns(BigDecimal.fromDouble(347661.5)) // balance
                returns(BigDecimal.fromDouble(0.0)) // 1 day
                returns(BigDecimal.fromDouble(0.0)) // 2 day
                returns(BigDecimal.fromDouble(0.0)) // 3 day
                returns(BigDecimal.fromDouble(0.0))
                returns(BigDecimal.fromDouble(0.0))
                returns(BigDecimal.fromDouble(0.0))
                returns(BigDecimal.fromDouble(0.0)) // 7 day
                returns(BigDecimal.fromDouble(10000.0)) // 8 day
            }
            repeat { returns(BigDecimal.fromDouble(0.0)) }
        }

        val result = sut.invoke(
            Uuid.new(),
            fixed(4.0),
            LocalDate(2025, 4, 30),
            LocalDate(2025, 5, 30)
        )

        
        assertEquals(1144.09, result.interest.toDouble(), 1e-2)
    }

    // The bind lambda reads loop state when it runs, so bind inside the DAO call like the real query does
    private fun bindingStatements(
        accountId: Uuid,
        fromDate: LocalDate,
        toDate: LocalDate
    ): List<SQLiteStatement> {
        val statements = mutableListOf<SQLiteStatement>()
        everySuspend { transactionsDaoMock.sumTransactions(any()) } calls { (q: RoomRawQuery) ->
            val statement = mock<SQLiteStatement>(MockMode.autofill)
            q.getBindingFunction().invoke(statement)
            statements.add(statement)
            BigDecimal.ZERO
        }
        runTest { sut.invoke(accountId, fixed(4.0), fromDate, toDate) }
        return statements
    }

    @Test
    fun `should bind account and start date to balance query`() {
        val accountId = Uuid.new()

        val statement = bindingStatements(accountId, LocalDate(2024, 1, 1), LocalDate(2024, 1, 1)).first()

        verify { statement.bindBlob(1, matches { it.contentEquals(accountId.toByteArray()) }) }
        verify { statement.bindText(2, DateTypeConverter.toString(LocalDate(2024, 1, 1).atTime(0, 0))) }
    }

    @Test
    fun `should bind account start date and day end to daily changes query`() {
        val accountId = Uuid.new()

        val statement = bindingStatements(accountId, LocalDate(2024, 1, 1), LocalDate(2024, 1, 2)).last()

        verify { statement.bindBlob(1, matches { it.contentEquals(accountId.toByteArray()) }) }
        verify { statement.bindText(2, DateTypeConverter.toString(LocalDate(2024, 1, 1).atTime(0, 0))) }
        verify { statement.bindText(3, DateTypeConverter.toString(LocalDate(2024, 1, 2).atTime(0, 0, 0))) }
    }
}
