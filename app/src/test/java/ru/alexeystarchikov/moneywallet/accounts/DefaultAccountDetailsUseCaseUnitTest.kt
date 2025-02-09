package ru.alexeystarchikov.moneywallet.accounts

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.DefaultAccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class DefaultAccountDetailsUseCaseUnitTest {
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var sut: DefaultAccountDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(id = Uuid.new(), suffix = "!", isPrefix = true, isMain = false).apply { setPreserveDecimals(false) }
    private val mainCurrency =
        Currency(id = Uuid.new(), suffix = "X", isPrefix = true, isMain = true).apply { setPreserveDecimals(false) }

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        currencyDaoMock = mockk<CurrencyDao>()
        every { currencyDaoMock.observeAll() } returns flowOf(listOf(mainCurrency, currency))
        currencyRateDaoMock = mockk<CurrencyRateDao>()
        every { currencyRateDaoMock.getRateForCurrency(any<Uuid>()) } returns 1.0

        val dbMock = mockk<MoneyWalletDatabaseInternal>()
        every { dbMock.currencyDao } returns currencyDaoMock
        every { dbMock.currencyRateDao } returns currencyRateDaoMock

        sut = DefaultAccountDetailsUseCase(MoneyWalletDatabase(dbMock))
    }

    @Test
    fun mapAdditionalDetails_shouldNotHaveExchangeRate_whenAccountCurrencyIsMain() = runTest {
        val details = sut(account, mainCurrency)
        Assertions.assertFalse(details.any { it.first == "exchange_rate" })
    }

    @Test
    fun mapAdditionalDetails_shouldNotHaveExchangeRate_whenAccountCurrencyIsNotMain_but_same_id() = runTest {
        mainCurrency.id = currency.id
        val details = sut(account, currency)
        Assertions.assertFalse(details.any { it.first == "exchange_rate" })
    }

    @Test
    fun mapAdditionalDetails_shouldHaveExchangeRate_whenAccountCurrencyIsNotMain() = runTest {
        val details = sut(account, currency)

        Assertions.assertTrue(details.any { it.first == "exchange_rate" })
        Assertions.assertTrue(details.any { it.first == "exchange_rate_balance" })
    }

    @Test
    fun mapAdditionalDetails_shouldHaveExchangeRateBalance_whenAccountCurrencyIsNotMain() =
        runTest {
            val details = sut(account, currency)
            Assertions.assertTrue(details.any { it.first == "exchange_rate_balance" })
        }

    @Test
    fun mapAdditionalDetails_shouldCalculateExchangeRateBalance_whenAccountCurrencyIsNotMain() =
        runTest {
            account.balance = BigDecimal(500)
            every { currencyRateDaoMock.getRateForCurrency(any<Uuid>()) } returns 1.5

            val details = sut(account, currency)

            Assertions.assertEquals(
                details.first { it.first == "exchange_rate_balance" }.second,
                "X750"
            )
        }
}
