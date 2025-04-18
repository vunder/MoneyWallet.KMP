package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class DefaultAccountDetailsUseCaseUnitTest {
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var sut: DefaultAccountDetailsUseCase
    private val account = Account(balance = BigDecimal.ZERO)
    private val currency =
        Currency(
            id = Uuid.new(),
            suffix = "!",
            isPrefix = true,
            isMain = false
        ).apply { setPreserveDecimals(false) }
    private val mainCurrency =
        Currency(
            id = Uuid.new(),
            suffix = "X",
            isPrefix = true,
            isMain = true
        ).apply { setPreserveDecimals(false) }

    @BeforeTest
    fun setup() {
        currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf(mainCurrency, currency))
        }
        currencyRateDaoMock = mock<CurrencyRateDao> {
            everySuspend { getRateForCurrency(any<Uuid>()) } returns 1.0
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { currencyRateDao } returns currencyRateDaoMock
        }

        sut = DefaultAccountDetailsUseCase(databaseMock)
    }

    @Test
    fun mapAdditionalDetails_shouldNotHaveExchangeRate_whenAccountCurrencyIsMain() = runTest {
        val details = sut(account, mainCurrency)
        assertFalse(details.any { it.first == "exchange_rate" })
    }

    @Test
    fun mapAdditionalDetails_shouldNotHaveExchangeRate_whenAccountCurrencyIsNotMain_but_same_id() =
        runTest {
            mainCurrency.id = currency.id
            val details = sut(account, currency)
            assertFalse(details.any { it.first == "exchange_rate" })
        }

    @Test
    fun mapAdditionalDetails_shouldHaveExchangeRate_whenAccountCurrencyIsNotMain() = runTest {
        val details = sut(account, currency)

        assertTrue(details.any { it.first == "exchange_rate" })
        assertTrue(details.any { it.first == "exchange_rate_balance" })
    }

    @Test
    fun mapAdditionalDetails_shouldHaveExchangeRateBalance_whenAccountCurrencyIsNotMain() =
        runTest {
            val details = sut(account, currency)
            assertTrue(details.any { it.first == "exchange_rate_balance" })
        }

    @Test
    fun mapAdditionalDetails_shouldCalculateExchangeRateBalance_whenAccountCurrencyIsNotMain() =
        runTest {
            account.balance = BigDecimal.fromInt(500)
            everySuspend { currencyRateDaoMock.getRateForCurrency(any<Uuid>()) } returns 1.5

            val details = sut(account, currency)

            assertEquals(
                details.first { it.first == "exchange_rate_balance" }.second,
                "X750"
            )
        }
}
