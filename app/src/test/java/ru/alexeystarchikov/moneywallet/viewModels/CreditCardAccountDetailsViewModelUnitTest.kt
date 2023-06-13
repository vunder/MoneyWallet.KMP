package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.jupiter.api.Assertions
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.any
import ru.alexeystarchikov.moneywallet.dao.*
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.*

@ExperimentalCoroutinesApi
class CreditCardAccountDetailsViewModelUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var sut: CreditCardAccountDetailsViewModel
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "$", isPrefix = true).apply { setPreserveDecimals(false) }
    private val accountWithCurrency = AccountWithCurrency().apply {
        account = this@CreditCardAccountDetailsViewModelUnitTest.account
        currency = this@CreditCardAccountDetailsViewModelUnitTest.currency
    }

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun prepare() {
        Dispatchers.setMain(testDispatcher)

        daoMock = Mockito.mock(AccountDao::class.java)
        Mockito.`when`(daoMock.getWithCurrencyFlow(any(UUID::class.java)))
            .thenReturn(flowOf(accountWithCurrency))
        Mockito.`when`(daoMock.getConfirmedBalance(any(UUID::class.java)))
            .thenReturn(flowOf(BigDecimal.ZERO))
        Mockito.`when`(daoMock.getBalance(any(UUID::class.java)))
            .thenReturn(BigDecimal.ZERO)

        val currencyDaoMock = Mockito.mock(CurrencyDao::class.java)
        Mockito.`when`(currencyDaoMock.mainCurrency())
            .thenReturn(flowOf(currency))

        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(dbMock.accountDao).thenReturn(daoMock)
        Mockito.`when`(dbMock.currencyDao).thenReturn(currencyDaoMock)

        timeServiceMock = Mockito.mock(TimeService::class.java)

        sut = CreditCardAccountDetailsViewModel(timeServiceMock, MoneyWalletDatabase(dbMock), SavedStateHandle())
    }

    @Test
    fun mapAdditionalDetails_shouldHaveNoGraceInformation_whenGracePeriodIsZero() = runTest {
        account.additionalInfo = Account.GRACE_PERIOD + "=0&" + Account.GRACE_PERIOD_DAY + "=10"

        sut.setAccountId(emptyGuid())
        val details = sut.additionalDetails.first()
        Assertions.assertEquals(0, details.count { it.first == "grace_period" })
    }

    @Test
    fun mapAdditionalDetails_shouldNotHaveGraceInformation_whenGraceDayIsZero() = runTest {
        account.additionalInfo = Account.GRACE_PERIOD + "=30&" + Account.GRACE_PERIOD_DAY + "=0"

        sut.setAccountId(emptyGuid())
        val details = sut.additionalDetails.first()
        Assertions.assertEquals(0, details.count { it.first == "grace_period" })
    }

    @Test
    fun mapAdditionalDetails_shouldCalculateStatementDebt() = runTest {
        // Today: 15.11
        // StatementDay: 3
        // GracePeriod: 30
        // StatementBalance: -10.000
        // Incomes after statement: +5.700
        val calendar = Calendar.getInstance().apply {
            set(2022, 10, 15)
        }
        Mockito.`when`(timeServiceMock.getCurrent()).thenReturn(calendar)
        Mockito.`when`(daoMock.getBalanceBeforeDate(any(UUID::class.java), any(Date::class.java)))
            .thenReturn(BigDecimal.valueOf(-10_000))
        Mockito.`when`(
            daoMock.getIncomesBetween(
                any(UUID::class.java),
                any(Date::class.java),
                any(Date::class.java)
            )
        ).thenReturn(BigDecimal.valueOf(+5_700))
        account.additionalInfo = Account.GRACE_PERIOD + "=30&" + Account.GRACE_PERIOD_DAY + "=3"

        sut.setAccountId(emptyGuid())
        val details = sut.additionalDetails.first()
        Assertions.assertEquals(
            "$${NumberFormat.getInstance().format(-4300)}",
            details.firstOrNull { it.first == "statement_debt" }?.second
        )
    }
}
