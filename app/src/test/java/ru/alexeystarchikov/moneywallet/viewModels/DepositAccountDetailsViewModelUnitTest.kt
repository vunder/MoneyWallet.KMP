package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.jupiter.api.Assertions
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.*

@ExperimentalCoroutinesApi
class DepositAccountDetailsViewModelUnitTest {
    private lateinit var daoMock: AccountDao
    private lateinit var timeServiceMock: TimeService
    private lateinit var sut: DepositAccountDetailsViewModel
    private val account = Account()
    private val currency =
        Currency(suffix = "$", isPrefix = true).apply { setPreserveDecimals(false) }
    private val accountWithCurrency = AccountWithCurrency().apply {
        account = this@DepositAccountDetailsViewModelUnitTest.account
        currency = this@DepositAccountDetailsViewModelUnitTest.currency
    }

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun prepare() {
        Dispatchers.setMain(testDispatcher)

        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        daoMock = Mockito.mock(AccountDao::class.java)
        Mockito.`when`(daoMock.getWithCurrencyFlow(any(UUID::class.java)))
            .thenReturn(flowOf(accountWithCurrency))
        Mockito.`when`(dbMock.accountDao).thenReturn(daoMock)

        Mockito.`when`(dbMock.currencyDao).thenReturn(Mockito.mock(CurrencyDao::class.java))
        Mockito.`when`(dbMock.accountDao).thenReturn(Mockito.mock(AccountDao::class.java))
        Mockito.`when`(dbMock.categoryDao).thenReturn(Mockito.mock(CategoryDao::class.java))
        Mockito.`when`(dbMock.projectDao).thenReturn(Mockito.mock(ProjectDao::class.java))

        timeServiceMock = Mockito.mock(TimeService::class.java)
        Mockito.`when`(timeServiceMock.getCurrent()).thenReturn(Calendar.getInstance())

        sut = DepositAccountDetailsViewModel(MoneyWalletDatabase(dbMock), timeServiceMock)
    }

    @Test
    fun mapAdditionalDetails_shouldCalculateInterest() = runTest {
        // Balance: 5000
        // Period: 30 days
        // InterestRate: 10%

        account.additionalInfo =
            "${Account.INTEREST_RATE_INFO}=10&${Account.SAVING_ACCOUNT_START_DATE}=2022-11-01 00:00:00&${Account.SAVING_ACCOUNT_END_DATE}=2022-11-30 00:00:00"
        account.balance = BigDecimal.valueOf(5000)

        sut.setAccountId(emptyGuid())
        val details = sut.additionalDetails.first()
        Assertions.assertEquals(
            "$${NumberFormat.getInstance().format(41.67)}",
            details.firstOrNull { it.first == "possible_interest" }?.second
        )
    }

    private fun <T> any(type: Class<T>): T = Mockito.any<T>(type)
}
