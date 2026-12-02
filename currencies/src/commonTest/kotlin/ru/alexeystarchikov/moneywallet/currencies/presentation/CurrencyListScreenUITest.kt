package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.currencies.application.CurrencyListViewModel
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyRateDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class CurrencyListScreenUITest {

    private fun buildViewModel(currencies: List<Currency>): CurrencyListViewModel {
        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(currencies)
        }
        val currencyRateDaoMock = mock<CurrencyRateDao> {
            every { all() } returns flowOf(emptyList())
            every { latestRates() } returns flowOf(emptyList())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { currencyRateDao } returns currencyRateDaoMock
        }
        val platformMock = mock<Platform> {
            every { getShortMonthNames() } returns (1..12).map { it.toString() }
        }
        val crashLoggerMock = mock<CrashLogger>()
        return CurrencyListViewModel(
            database = dbMock,
            currencyInfoRepository = mock(),
            dashboardStorage = mock(),
            platform = platformMock,
            crashLogger = crashLoggerMock
        )
    }

    @Test
    fun showsCurrencyItemsWhenListIsNonEmpty() = runComposeUiTest {
        val viewModel = buildViewModel(
            listOf(
                Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true),
                Currency(id = Uuid.random(), name = "Euro", isoCode = "EUR", isMain = false)
            )
        )

        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                CurrencyListScreen(
                    viewModel = viewModel,
                    onCurrencyEdit = {},
                    onGoBack = {}
                )
            }
        }

        onNodeWithText("USD").assertIsDisplayed()
        onNodeWithText("EUR").assertIsDisplayed()
    }

    @Test
    fun showsNoItemsWhenListIsEmpty() = runComposeUiTest {
        val viewModel = buildViewModel(emptyList())

        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                CurrencyListScreen(
                    viewModel = viewModel,
                    onCurrencyEdit = {},
                    onGoBack = {}
                )
            }
        }

        onNodeWithText("USD").assertDoesNotExist()
    }
}
