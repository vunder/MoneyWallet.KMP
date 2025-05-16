package ru.alexeystarchikov.moneywallet.transaction_edit.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.sequentially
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
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CurrencyTransferViewModelUnitTest {
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var platformMock: Platform
    private lateinit var sut: CurrencyTransferViewModel

    @BeforeTest
    fun setup() {
        currencyDaoMock = mock {
            everySuspend { getForAccount(any()) } returns Currency.UNKNOWN
        }
        currencyRateDaoMock = mock {
            everySuspend { getRateForCurrency(any()) } returns 1.0
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns currencyDaoMock
            every { currencyRateDao } returns currencyRateDaoMock
        }

        platformMock = mock<Platform> {
            every {
                formatNumber(any<Double>(), any<Int?>())
            } calls { (number: Double, digits: Int?) -> "$number with $digits" }
            every { decimalSeparator } returns "."
        }

        sut = CurrencyTransferViewModel(
            database = databaseMock,
            currencyInfoRepository = mock(),
            platform = platformMock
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

        assertEquals("16.7", sut.sourceAmountText().first())
    }

    @Test
    fun `init should set source amount value`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        assertEquals("3", sut.sourceAmountText().first())
    }

    @Test
    fun `updateRate should update rate text`() = runTest {
        sut.init(
            sourceAmount = BigDecimal.fromDouble(3.0, DecimalMode.US_CURRENCY),
            emptyGuid(),
            emptyGuid(),
            destAmount = BigDecimal.ONE
        ).join()

        sut.updateRate("2")

        assertEquals("2", sut.rateText().first())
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

            assertEquals(-4.0, sut.destAmount().first().toDouble(), 1e-2)
        }

    @Test
    fun `init should calculate destAmount if no source destAmount when dest currency as main`() =
        runTest {
            everySuspend { currencyDaoMock.getForAccount(any()) } sequentially {
                returns(Currency(digits = 2, isMain = false))
                returns(Currency(digits = 2, isMain = true))
            }
            everySuspend { currencyRateDaoMock.getRateForCurrency(any()) } sequentially {
                returns(3.5)
                returns(1.0)
            }

            sut.init(
                sourceAmount = BigDecimal.fromDouble(-10.0),
                sourceAccountId = emptyGuid(),
                destAccountId = emptyGuid(),
                destAmount = null
            ).join()

            assertEquals(-35.0, sut.destAmount().first().toDouble(), 1e-2)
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

        assertEquals(11.0, sut.destAmount().first().toDouble(), 1e-2)
    }
}