package ru.alexeystarchikov.moneywallet.currencies.application

import app.cash.turbine.test
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRateInfo
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.uuid.Uuid

class CurrencyListViewModelUnitTest {
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var currencyRateDaoMock: CurrencyRateDao
    private lateinit var currencyInfoRepoMock: CurrencyInfoRepository
    private lateinit var dashboardTotalsMock: DashboardTotalsStorage
    private lateinit var platformMock: Platform
    private lateinit var crashLoggerMock: CrashLogger
    private lateinit var sut: CurrencyListViewModel

    private val testMainCurrency = Currency(isoCode = "main", isMain = true)
    private val testCurrencyModel = CurrencyModel(
        id = Uuid.NIL,
        name = "",
        isoCode = "",
        suffix = "",
        isMain = false,
        rateText = "",
        dateText = ""
    )

    @BeforeTest
    fun setup() {
        currencyDaoMock = mock {
            every { observeAll() } returns flowOf(listOf(testMainCurrency))
        }
        currencyRateDaoMock = mock {
            every { all() } returns emptyFlow()
            every { latestRates() } returns flowOf(emptyList())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { currencyRateDao } returns currencyRateDaoMock
        }
        currencyInfoRepoMock = mock()
        dashboardTotalsMock = mock()
        platformMock = mock {
            every { getShortMonthNames() } returns (1..12).map { it.toString() }
        }
        crashLoggerMock = mock {
            every { logError(any<Throwable>(), any<String>()) } returns Unit
        }

        sut = CurrencyListViewModel(
            dbMock,
            currencyInfoRepoMock,
            dashboardTotalsMock,
            platformMock,
            crashLoggerMock
        )
    }

    @Test
    fun `refreshCurrencyRate should get rate with currency and main currency`() = runTest {
        everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns emptyFlow()

        sut.refreshCurrencyRate(testCurrencyModel.copy(isoCode = "foo")).join()

        verify { currencyInfoRepoMock.getCurrencyRate("foo", "main") }
    }

    @Test
    fun `refreshCurrencyRate should set rateUpdateEvent flow to GettingValue`() = runTest {
        everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns emptyFlow()

        sut.refreshCurrencyRate(testCurrencyModel).join()

        assertEquals(RateUpdateEvent.GettingValue, sut.rateUpdateEvent.first())
    }

    @Test
    fun `refreshCurrencyRate should set rateUpdateEvent flow to Error in case of exception`() =
        runTest {
            everySuspend {
                currencyInfoRepoMock.getCurrencyRate(
                    any(),
                    any()
                )
            } returns flow { throw Throwable("foo error") }

            sut.refreshCurrencyRate(testCurrencyModel).join()

            sut.rateUpdateEvent.test {
                skipItems(1)
                val state = awaitItem()
                assertIs<RateUpdateEvent.Error>(state)
                assertEquals("foo error", state.message)
            }
        }

    @Test
    fun `refreshCurrencyRate should set rateUpdateEvent flow to NotFound when result is null`() =
        runTest {
            everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns flowOf(null)

            sut.refreshCurrencyRate(testCurrencyModel.copy(isoCode = "NULL")).join()

            sut.rateUpdateEvent.test {
                skipItems(1)
                val state = awaitItem()
                assertIs<RateUpdateEvent.NotFound>(state)
                assertEquals("NULL", state.isoCode)
            }
        }

    @Test
    fun `refreshCurrencyRate should set rateUpdateEvent flow to NotFound when result has no code`() =
        runTest {
            everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns flowOf(
                CurrencyRateInfo(mainCode = "main", code = "")
            )

            sut.refreshCurrencyRate(testCurrencyModel.copy(isoCode = "EMPTY")).join()

            sut.rateUpdateEvent.test {
                skipItems(1)
                val state = awaitItem()
                assertIs<RateUpdateEvent.NotFound>(state)
                assertEquals("EMPTY", state.isoCode)
            }
        }

    @Test
    fun `refreshCurrencyRate should set rateUpdateEvent flow to None when no currency rates`() =
        runTest {
            everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns flowOf(
                CurrencyRateInfo(mainCode = "main", code = "code")
            )
            every { currencyRateDaoMock.latestRates() } returns flowOf(emptyList())

            sut.refreshCurrencyRate(testCurrencyModel).join()

            sut.rateUpdateEvent.test {
                skipItems(1)
                val state = awaitItem()
                assertIs<RateUpdateEvent.None>(state)
            }
        }

    @Test
    fun `refreshCurrencyRate should set rateUpdateEvent flow to None when currency rate not found`() =
        runTest {
            everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns flowOf(
                CurrencyRateInfo(mainCode = "main", code = "code")
            )
            every { currencyRateDaoMock.latestRates() } returns flowOf(
                listOf(
                    CurrencyRate(parentCurrencyId = Uuid.random())
                )
            )

            sut.refreshCurrencyRate(testCurrencyModel).join()

            sut.rateUpdateEvent.test {
                skipItems(1)
                val state = awaitItem()
                assertIs<RateUpdateEvent.None>(state)
            }
        }

    @Test
    fun `refreshCurrencyRate should set rateUpdateEvent flow to None when new rate date is before existing rate date`() =
        runTest {
            everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns flowOf(
                CurrencyRateInfo(
                    mainCode = "main",
                    code = "code",
                    updateTime = LocalDateTime(
                        2025,
                        1,
                        1,
                        1,
                        0
                    ).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
                )
            )
            val id = Uuid.random()
            every { currencyRateDaoMock.latestRates() } returns flowOf(
                listOf(
                    CurrencyRate(
                        parentCurrencyId = id,
                        date = LocalDateTime(
                            2025,
                            1,
                            1,
                            2,
                            0
                        )
                    )
                )
            )

            sut.refreshCurrencyRate(testCurrencyModel.copy(id = id)).join()

            sut.rateUpdateEvent.test {
                skipItems(1)
                val state = awaitItem()
                assertIs<RateUpdateEvent.None>(state)
                verifySuspend(VerifyMode.not) {
                    currencyDaoMock.add(any())
                    dashboardTotalsMock.reset()
                }
            }
        }

    @Test
    fun `refreshCurrencyRate should process new rate`() =
        runTest {
            val date = LocalDateTime(
                2025,
                1,
                1,
                20,
                0
            )
            everySuspend { currencyRateDaoMock.add(any()) } returns Unit
            everySuspend { dashboardTotalsMock.reset() } returns Unit
            everySuspend { currencyInfoRepoMock.getCurrencyRate(any(), any()) } returns flowOf(
                CurrencyRateInfo(
                    mainCode = "main",
                    code = "code",
                    updateTime = date.toInstant(TimeZone.currentSystemDefault())
                        .toEpochMilliseconds(),
                    rate = 42.42
                )
            )
            val id = Uuid.random()
            every { currencyRateDaoMock.latestRates() } returns flowOf(
                listOf(
                    CurrencyRate(
                        parentCurrencyId = id,
                        date = LocalDateTime(
                            2025,
                            1,
                            1,
                            2,
                            0
                        )
                    )
                )
            )

            sut.refreshCurrencyRate(testCurrencyModel.copy(id = id)).join()

            sut.rateUpdateEvent.test {
                skipItems(1)
                val state = awaitItem()

                verifySuspend { currencyRateDaoMock.add(matches { it.date == date && it.rate == 42.42 && it.parentCurrencyId == id }) }
                assertIs<RateUpdateEvent.Updated>(state)
                assertEquals(1, state.updatedCount)
                verifySuspend { dashboardTotalsMock.reset() }
            }
        }
}
