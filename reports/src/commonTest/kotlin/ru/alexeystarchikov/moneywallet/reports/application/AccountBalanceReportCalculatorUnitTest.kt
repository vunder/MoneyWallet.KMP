package ru.alexeystarchikov.moneywallet.reports.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifyNoMoreCalls
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilder
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.uuid.Uuid

class AccountBalanceReportCalculatorUnitTest {
    private lateinit var configurationMock: ReportConfiguration
    private lateinit var queryBuilderFactoryMock: ReportQueryConditionBuilderFactory
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var platformMock: Platform

    private lateinit var sut: AccountBalanceReportCalculator

    @BeforeTest
    fun setup() {
        configurationMock = mock()
        val builderMock = mock<ReportQueryConditionBuilder> {
            every { applyCategoriesFilter(any()) } calls { this@mock }
            every { applyReceiversFilter(any()) } calls { this@mock }
            every { applyProjectsFilter(any()) } calls { this@mock }
            every { applyConfirmationFilter(any()) } calls { this@mock }
            every { applyTagsFilter(any()) } calls { this@mock }
            every { hasCategories() } returns false
            every { hasProjects() } returns false
            every { build() } returns ""
        }
        queryBuilderFactoryMock = mock {
            every { create(any()) } returns builderMock
        }
        transactionDaoMock = mock()
        accountDaoMock = mock()
        currencyDaoMock = mock {
            everySuspend { main() } returns null
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { transactionDao } returns transactionDaoMock
            every { accountDao } returns accountDaoMock
            every { currencyDao } returns currencyDaoMock
        }

        preferenceAccessorMock = mock {
            every { preserveDecimalsFlow } returns flowOf(true)
        }
        platformMock = mock()

        sut = AccountBalanceReportCalculator(
            configurationMock,
            queryBuilderFactoryMock,
            databaseMock,
            preferenceAccessorMock,
            platformMock
        )
    }

    @Test
    fun `weekly dates should move to the adjacent week for every day of a Sunday-first week`() {
        every { platformMock.firstDayOfWeek } returns 7
        // 20-26 December 2026 are Sunday-Saturday
        (20..26).forEach { day ->
            val date = LocalDate(2026, 12, day)
            assertEquals(LocalDate(2026, 12, 27), sut.increaseDate(date, ReportFrequency.Week), "Next for $day")
            assertEquals(LocalDate(2026, 12, 13), sut.decreaseDate(date, ReportFrequency.Week), "Previous for $day")
        }
    }

    @Test
    fun `calculate should have no calls when no transactions`() = runTest {
        everySuspend { transactionDaoMock.noTransactions() } returns true

        sut.calculate { }

        verifySuspend { transactionDaoMock.noTransactions() }
        verifyNoMoreCalls(
            transactionDaoMock,
            accountDaoMock,
            configurationMock,
            preferenceAccessorMock,
            platformMock
        )
    }

    @Test
    fun `calculate should return empty result  when no transactions`() = runTest {
        everySuspend { transactionDaoMock.noTransactions() } returns true

        val result = sut.calculate { }

        assertSame(ReportCalculationResult.EMPTY, result)
    }

    @Test
    fun `calculate should get accounts from configuration and do not get rating from db`() =
        runTest {
            everySuspend { transactionDaoMock.noTransactions() } returns false
            every { configurationMock.currencyId } returns Uuid.NIL
            every { configurationMock.accounts } returns listOf(Uuid.random())
            every { configurationMock.getDateRange(any()) } returns ReportDateRange.Months1
            every { configurationMock.isAllTheTime(any()) } returns false
            every { configurationMock.getDateRange(any(), any()) } returns Unit
            every { configurationMock.reportFrequency(any()) } returns ReportFrequency.Month
            every { platformMock.getShortMonthNames() } returns (1..12).map { it.toString() }
            everySuspend { accountDaoMock.get(any()) } returns Account.UNKNOWN
            everySuspend { transactionDaoMock.sumTransactions(any()) } returns BigDecimal.zero()

            sut.calculate { }

            verify { configurationMock.accounts }
            verifySuspend(VerifyMode.not) {
                accountDaoMock.getAccountIdsByUsageRating(any(), any())
            }
        }

    @Test
    fun `calculate should get accounts from database when configuration is null`() = runTest {
        everySuspend { transactionDaoMock.noTransactions() } returns false
        everySuspend {
            accountDaoMock.getAccountIdsByUsageRating(any(), any())
        } returns listOf(Uuid.NIL)
        every { configurationMock.currencyId } returns Uuid.NIL
        every { configurationMock.accounts } returns null
        every { configurationMock.getDateRange(any()) } returns ReportDateRange.Months1
        every { configurationMock.isAllTheTime(any()) } returns false
        every { configurationMock.getDateRange(any(), any()) } returns Unit
        every { configurationMock.reportFrequency(any()) } returns ReportFrequency.Month
        every { platformMock.getShortMonthNames() } returns (1..12).map { it.toString() }
        everySuspend { accountDaoMock.get(any()) } returns Account.UNKNOWN
        everySuspend { transactionDaoMock.sumTransactions(any()) } returns BigDecimal.zero()

        sut.calculate { }

        verify { configurationMock.accounts }
        verifySuspend { accountDaoMock.getAccountIdsByUsageRating(any(), any()) }
    }
}
