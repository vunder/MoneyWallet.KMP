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
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.UUID

@ExperimentalCoroutinesApi
class AccountDetailsViewModelUnitTest {
    private lateinit var accountDaoMock: AccountDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var sut: AccountDetailsViewModel
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(suffix = "$", isPrefix = true, id = UUID.randomUUID()).apply {
            setPreserveDecimals(
                false
            )
        }
    private val mainCurrency =
        Currency(
            suffix = "X",
            isPrefix = true,
            isMain = true,
            id = UUID.randomUUID()
        ).apply { setPreserveDecimals(false) }
    private val accountWithCurrency = AccountWithCurrency().apply {
        account = this@AccountDetailsViewModelUnitTest.account
        currency = this@AccountDetailsViewModelUnitTest.currency
    }

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun prepare() {
        Dispatchers.setMain(testDispatcher)

        accountDaoMock = Mockito.mock(AccountDao::class.java)
        Mockito.`when`(accountDaoMock.getWithCurrencyFlow(any(UUID::class.java)))
            .thenReturn(flowOf(accountWithCurrency))
        Mockito.`when`(accountDaoMock.getBalance(any(UUID::class.java)))
            .thenReturn(BigDecimal.ZERO)

        currencyDaoMock = Mockito.mock(CurrencyDao::class.java)
        Mockito.`when`(currencyDaoMock.observeAll())
            .thenReturn(flowOf(listOf(currency, mainCurrency)))

        currencyRateDaoMock = Mockito.mock(CurrencyRateDao::class.java)
        Mockito.`when`(currencyRateDaoMock.getRateForCurrency(any(UUID::class.java)))
            .thenReturn(1.0)

        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(dbMock.accountDao).thenReturn(accountDaoMock)
        Mockito.`when`(dbMock.currencyDao).thenReturn(currencyDaoMock)
        Mockito.`when`(dbMock.currencyRateDao).thenReturn(currencyRateDaoMock)

        sut = AccountDetailsViewModel(MoneyWalletDatabase(dbMock), SavedStateHandle())
    }

    @Test
    fun mapAdditionalDetails_shouldNotHaveExchangeRate_whenAccountCurrencyIsMain() = runTest {
        accountWithCurrency.currency = mainCurrency

        sut.setAccountId(emptyGuid())

        val details = sut.additionalDetails.first()
        Assertions.assertFalse(details.any { it.first == "exchange_rate" })
    }

    @Test
    fun mapAdditionalDetails_shouldHaveExchangeRate_whenAccountCurrencyIsNotMain() = runTest {
        sut.setAccountId(emptyGuid())

        val details = sut.additionalDetails.first()

        Assertions.assertTrue(details.any { it.first == "exchange_rate" })
        Assertions.assertTrue(details.any { it.first == "exchange_rate_balance" })
    }

    @Test
    fun mapAdditionalDetails_shouldHaveExchangeRateBalance_whenAccountCurrencyIsNotMain() =
        runTest {
            sut.setAccountId(emptyGuid())

            val details = sut.additionalDetails.first()
            Assertions.assertTrue(details.any { it.first == "exchange_rate_balance" })
        }

    @Test
    fun mapAdditionalDetails_shouldCalculateExchangeRateBalance_whenAccountCurrencyIsNotMain() =
        runTest {
            account.balance = BigDecimal(500)
            Mockito.`when`(accountDaoMock.getBalance(any(UUID::class.java)))
                .thenReturn(BigDecimal(500))
            Mockito.`when`(currencyRateDaoMock.getRateForCurrency(any(UUID::class.java)))
                .thenReturn(1.5)

            sut.setAccountId(emptyGuid())

            val details = sut.additionalDetails.first()
            Assertions.assertEquals(
                details.first { it.first == "exchange_rate_balance" }.second,
                "X750"
            )
        }
}
