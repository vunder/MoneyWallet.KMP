package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verifyNoMoreCalls
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertSame

class AccountBalanceReportCalculatorUnitTest {
    private lateinit var configurationMock: ReportConfiguration
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var accountDaoMock: AccountDao
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var platformMock: Platform

    private lateinit var sut: AccountBalanceReportCalculator

    @BeforeTest
    fun setup() {
        configurationMock = mock()
        transactionDaoMock = mock()
        accountDaoMock = mock()

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { transactionDao } returns transactionDaoMock
            every { accountDao } returns accountDaoMock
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
}