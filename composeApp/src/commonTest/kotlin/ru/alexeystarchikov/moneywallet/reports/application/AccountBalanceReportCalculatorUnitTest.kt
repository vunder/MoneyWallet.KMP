package ru.alexeystarchikov.moneywallet.reports.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifyNoMoreCalls
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertSame
import kotlin.uuid.Uuid

class AccountBalanceReportCalculatorUnitTest {
    private lateinit var configurationMock: ReportConfiguration
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var platformMock: Platform

    private lateinit var sut: AccountBalanceReportCalculator

    @BeforeTest
    fun setup() {
        configurationMock = mock()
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

        preferenceAccessorMock = mock()
        platformMock = mock()

        sut = AccountBalanceReportCalculator(
            configurationMock,
            databaseMock,
            preferenceAccessorMock,
            platformMock
        )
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
            every { configurationMock.receivers } returns emptyList()
            every { configurationMock.considerEmptyReceiver() } returns false
            every { configurationMock.categories } returns emptyList()
            every { configurationMock.considerEmptyCategory() } returns false
            every { configurationMock.projects } returns emptyList()
            every { configurationMock.considerEmptyProject() } returns false
            every { configurationMock.confirmation() } returns ConfirmStatus.AnyTransaction
            every { configurationMock.withoutTags() } returns true
            every { configurationMock.tags } returns emptyList()
            every { configurationMock.reportFrequency(any()) } returns ReportFrequency.Month
            every { platformMock.getShortMonthNames() } returns (1..12).map { it.toString() }
            everySuspend { accountDaoMock.get(any()) } returns Account.UNKNOWN
            everySuspend { transactionDaoMock.sumTransactions(any()) } returns BigDecimal.zero()

            sut.calculate { }

            verify { configurationMock.accounts }
            verifySuspend(VerifyMode.exactly(0)) {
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
        every { configurationMock.receivers } returns emptyList()
        every { configurationMock.considerEmptyReceiver() } returns false
        every { configurationMock.categories } returns emptyList()
        every { configurationMock.considerEmptyCategory() } returns false
        every { configurationMock.projects } returns emptyList()
        every { configurationMock.considerEmptyProject() } returns false
        every { configurationMock.confirmation() } returns ConfirmStatus.AnyTransaction
        every { configurationMock.withoutTags() } returns true
        every { configurationMock.tags } returns emptyList()
        every { configurationMock.reportFrequency(any()) } returns ReportFrequency.Month
        every { platformMock.getShortMonthNames() } returns (1..12).map { it.toString() }
        everySuspend { accountDaoMock.get(any()) } returns Account.UNKNOWN
        everySuspend { transactionDaoMock.sumTransactions(any()) } returns BigDecimal.zero()

        sut.calculate { }

        verify { configurationMock.accounts }
        verifySuspend { accountDaoMock.getAccountIdsByUsageRating(any(), any()) }
    }
}