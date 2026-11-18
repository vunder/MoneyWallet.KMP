package ru.alexeystarchikov.moneywallet.transaction_edit.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.sequentially
import dev.mokkery.answering.sequentiallyReturns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CurrencyTransferViewModelUnitTest {
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var platformMock: Platform
    private lateinit var sut: CurrencyTransferViewModel

    @BeforeTest
    fun setup() {
        currencyDaoMock = mock {
            everySuspend { getForAccount(any()) } returns Currency.UNKNOWN.copy(isMain = false)
        }
        currencyRateDaoMock = mock {
            everySuspend { getRateForCurrency(any()) } returns 1.0
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
        }

        platformMock = mock {
            every {
                formatNumber(any(), any())
            } calls { (number: Double, digits: Int?) -> "$number with $digits" }
            every { decimalSeparator } returns "."
        }

        sut = CurrencyTransferViewModel(
            database = databaseMock,
            currencyInfoRepository = mock(),
            platform = platformMock,
            crashLogger = mock()
        )
    }

    @Test
    fun `init should set source amount abs value`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(-16.7, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        assertEquals("16.7", sut.uiState.first().sourceAmountText)
    }

    @Test
    fun `init should set source amount value`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        assertEquals("3", sut.uiState.first().sourceAmountText)
    }

    @Test
    fun `init should set rate text`() = runTest {
        everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentiallyReturns listOf(
            1.0,
            4.0
        )

        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        assertEquals("0.25 with 4", sut.uiState.first().exchangeRateText)
    }

    @Test
    fun `init should calculate destAmount if no source destAmount when source currency is main`() =
        runTest {
            everySuspend { currencyDaoMock.getForAccount(any()) } sequentially {
                returns(Currency(digits = 2, isMain = true))
                returns(Currency(digits = 2, isMain = false))
            }
            everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentially {
                returns(1.0)
                returns(2.5)
            }

            sut.init(
                sourceAmount = BigDecimal.fromDouble(-10.0),
                sourceAccountId = emptyGuid(),
                destAccountId = emptyGuid(),
                destAmount = null
            ).join()

            assertEquals(-4.0, sut.destAmount.first().toDouble(), 1e-2)
        }

    @Test
    fun `init should calculate destAmount if no source destAmount when dest currency as main`() =
        runTest {
            everySuspend { currencyDaoMock.getForAccount(any()) } sequentiallyReturns listOf(
                Currency(name = "c1", digits = 2, isMain = false),
                Currency(name = "c2", digits = 2, isMain = true)
            )
            everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentiallyReturns listOf(
                3.5,
                1.0
            )

            sut.init(
                sourceAmount = BigDecimal.fromDouble(-10.0),
                sourceAccountId = emptyGuid(),
                destAccountId = emptyGuid(),
                destAmount = null
            ).join()

            assertEquals(-35.0, sut.destAmount.first().toDouble(), 1e-2)
        }

    @Test
    fun `init should calculate have same destAmount as source destAmount`() = runTest {
        everySuspend { currencyDaoMock.getForAccount(any()) } sequentially {
            returns(Currency(digits = 2, isMain = true))
            returns(Currency(digits = 2, isMain = false))
        }
        everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentially {
            returns(1.0)
            returns(3.5)
        }

        sut.init(
            sourceAmount = BigDecimal.fromDouble(-10.0),
            sourceAccountId = emptyGuid(),
            destAccountId = emptyGuid(),
            destAmount = BigDecimal.fromDouble(11.0)
        ).join()

        assertEquals(11.0, sut.destAmount.first().toDouble(), 1e-2)
    }

    @Test
    fun `init should set amount as source amount when destAmount is null and currency rate is zero`() =
        runTest {
            everySuspend { currencyDaoMock.getForAccount(any()) } sequentially {
                returns(Currency(digits = 2, isMain = true))
                returns(Currency(digits = 2, isMain = false))
            }
            everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentially {
                returns(0.0)
                returns(0.0)
            }

            sut.init(
                sourceAmount = BigDecimal.fromDouble(-10.0),
                sourceAccountId = emptyGuid(),
                destAccountId = emptyGuid(),
                destAmount = null
            ).join()

            assertEquals(-10.0, sut.destAmount.first().toDouble(), 1e-2)
        }

    @Test
    fun `updateRate should not update rate text`() = runTest {
        everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentiallyReturns listOf(
            1.0,
            2.0
        )
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateRate("2.1")

        assertEquals("0.5 with 4", sut.uiState.first().exchangeRateText)
    }

    @Test
    fun `updateRate should update dest amount with new value when exchange rate is reversed`() =
        runTest {
            everySuspend { currencyDaoMock.getForAccount(any()) } sequentially {
                returns(Currency(digits = 2, isMain = true))
                returns(Currency(digits = 2, isMain = false))
            }
            everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentiallyReturns listOf(
                1.0,
                2.0
            )
            sut.init(
                sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
                emptyGuid(),
                emptyGuid(),
                destAmount = BigDecimal.ONE
            ).join()

            sut.updateRate("4")

            assertEquals(0.75, sut.destAmount.first().toDouble(), 1e-2)
        }

    @Test
    fun `updateRate should set error state to rate when value is invalid`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateRate("4,1.1")

        assertTrue(sut.uiState.first().exchangeRateError)
    }

    @Test
    fun `updateRate should reset error state to rate when value become valid`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateRate("4,1.1")
        sut.updateRate("4,1")

        assertFalse(sut.uiState.first().exchangeRateError)
    }

    @Test
    fun `updateRate should reset amount error state when setting valid rate`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateAmount("4,1.1")
        sut.updateRate("4,1")

        assertFalse(sut.uiState.first().amountError)
        assertFalse(sut.uiState.first().exchangeRateError)
    }

    @Test
    fun `updateAmount should set error state to amount when value is invalid`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateAmount("4,1.1")

        assertTrue(sut.uiState.first().amountError)
    }

    @Test
    fun `updateAmount should reset error state to amount when value become valid`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateAmount("4,1.1")
        sut.updateAmount("4,1")

        assertFalse(sut.uiState.first().amountError)
    }

    @Test
    fun `updateAmount should reset rate error state when setting valid amount`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateRate("4,1.1")
        sut.updateAmount("4,1")

        assertFalse(sut.uiState.first().amountError)
        assertFalse(sut.uiState.first().exchangeRateError)
    }

    private suspend fun initWithCurrencies(
        sourceIsMain: Boolean,
        destIsMain: Boolean,
        sourceAmount: Double
    ): Pair<String, String> {
        everySuspend { currencyDaoMock.getForAccount(any()) } sequentiallyReturns listOf(
            Currency(isoCode = "SRC", digits = 2, isMain = sourceIsMain),
            Currency(isoCode = "DST", digits = 2, isMain = destIsMain)
        )
        sut.init(
            sourceAmount = BigDecimal.fromDouble(sourceAmount),
            sourceAccountId = emptyGuid(),
            destAccountId = emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()
        val state = sut.uiState.first()
        return state.currencyCode to state.exchangeCurrencyCode
    }

    @Test
    fun `init should show dest to source codes when both currencies are main`() = runTest {
        assertEquals(
            "SRC" to "DST",
            initWithCurrencies(
                sourceIsMain = true,
                destIsMain = true,
                sourceAmount = -10.0
            )
        )
    }

    @Test
    fun `init should show source to dest codes when source is main and amount is negative`() =
        runTest {
            assertEquals(
                "SRC" to "DST",
                initWithCurrencies(
                    sourceIsMain = true,
                    destIsMain = false,
                    sourceAmount = -10.0
                )
            )
        }

    @Test
    fun `init should show dest to source codes when source is main and amount is positive`() =
        runTest {
            assertEquals(
                "DST" to "SRC",
                initWithCurrencies(
                    sourceIsMain = true,
                    destIsMain = false,
                    sourceAmount = 10.0
                )
            )
        }

    @Test
    fun `init should show dest to source codes when dest is main and amount is negative`() =
        runTest {
            assertEquals(
                "DST" to "SRC",
                initWithCurrencies(
                    sourceIsMain = false,
                    destIsMain = true,
                    sourceAmount = -10.0
                )
            )
        }

    @Test
    fun `init should show source to dest codes when dest is main and amount is positive`() =
        runTest {
            assertEquals(
                "SRC" to "DST",
                initWithCurrencies(
                    sourceIsMain = false,
                    destIsMain = true,
                    sourceAmount = 10.0
                )
            )
        }

    @Test
    fun `updateAmount parses grouped amounts with either decimal separator`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        for (input in listOf("1,234.5", "1 234,5")) {
            sut.updateAmount(input)
            assertEquals(0, BigDecimal.parseString("1234.5").compareTo(sut.destAmount.value), input)
            assertFalse(sut.uiState.first().amountError, input)
        }
    }

    @Test
    fun `updateAmount keeps all typed digits`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateAmount("12345678901234567.89")

        assertEquals(0, BigDecimal.parseString("12345678901234567.89").compareTo(sut.destAmount.value))
    }

    @Test
    fun `updateAmount with garbage keeps amount and sets error`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateAmount("abc")

        assertTrue(sut.uiState.first().amountError)
        assertEquals(0, BigDecimal.ONE.compareTo(sut.destAmount.value))
    }
}
