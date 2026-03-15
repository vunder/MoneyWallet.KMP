package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import io.github.koalaplot.core.util.toString
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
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
    private lateinit var platformMock: Platform
    private lateinit var transactionPreferencesMock: TransactionPreferenceAccessor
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
        currencyDaoMock = mock {
            every { observeAll() } returns flowOf(listOf(mainCurrency, currency))
        }
        currencyRateDaoMock = mock {
            everySuspend { getRateForCurrency(any()) } returns 1.0
        }

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { currencyRateDao } returns currencyRateDaoMock
        }
        platformMock = mock {
            every {
                formatNumber(
                    any(),
                    any()
                )
            } calls { (value: Double, _: Int) -> value.toString(0) }
        }
        transactionPreferencesMock = mock {
            every { preserveDecimalsFlow } returns flowOf(true)
        }

        sut = DefaultAccountDetailsUseCase(databaseMock, platformMock, transactionPreferencesMock)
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
