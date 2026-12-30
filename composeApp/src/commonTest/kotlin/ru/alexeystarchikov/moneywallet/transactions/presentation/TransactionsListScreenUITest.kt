package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.transactions_filter_hide_total_sum
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.KpiDrillDown
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsListViewModel
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class TransactionsListScreenUITest {

    private fun savedStateOf(vararg values: Pair<String, String>) = SavedStateHandle(
        mapOf("review" to KpiDrillDown.Total.wireName, *values)
    )

    private fun createViewModel(savedState: SavedStateHandle): TransactionsListViewModel {
        val currency = Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true)

        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf(currency))
        }
        val transactionDaoMock = mock<TransactionDao> {
            every { getTransactionsDetails(any()) } calls { EmptyPagingSource() }
            every { sumTransactionsLive(any()) } returns flowOf(BigDecimal.fromInt(10))
            every { countTransactionsLive(any()) } returns flowOf(2)
        }
        val dbMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { transactionDao } returns transactionDaoMock
        }
        val appPrefsMock = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
            every { yearlyDashboardValuesMonthFlow } returns flowOf(1)
            every { transactionOperationsFlow } returns flowOf(TransactionOperations.DefaultSet)
        }
        val txPrefsMock = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { preserveDecimalsFlow } returns flowOf(false)
            every { dateFormatFlow } returns flowOf("dd/MM/yyyy")
            every { timeFormat } returns "HH:mm"
            every { showTimeFlow } returns flowOf(false)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields(0))
            every { groupTransactionsFlow } returns flowOf(false)
        }
        val platformMock = mock<Platform>(MockMode.autofill) {
            every { shortDateFormat } returns "dd/MM/yyyy"
        }
        val useCasesFactoryMock = mock<TransactionsUseCasesFactory>(MockMode.autofill)
        val widgetHelperMock = mock<WidgetHelper>(MockMode.autofill)

        return TransactionsListViewModel(
            database = dbMock,
            savedStateHandle = savedState,
            applicationPrefsAccessor = appPrefsMock,
            transactionPrefsAccessor = txPrefsMock,
            useCasesFactory = useCasesFactoryMock,
            widgetHelper = widgetHelperMock,
            platform = platformMock,
            crashLogger = mock<CrashLogger>(MockMode.autofill)
        )
    }

    private class SnackbarRecorder {
        val hostState = SnackbarHostState()
        var resetText = ""
        var shownCount = 0
    }

    private fun ComposeUiTest.setScreen(vm: TransactionsListViewModel): SnackbarRecorder {
        val recorder = SnackbarRecorder()
        setContent {
            recorder.resetText = stringResource(Res.string.transactions_filter_hide_total_sum)
            LaunchedEffect(Unit) {
                snapshotFlow { recorder.hostState.currentSnackbarData }
                    .filterNotNull()
                    .collect { recorder.shownCount++ }
            }
            CompositionLocalProvider(LocalSnackbarHostState provides recorder.hostState) {
                TransactionsListScreen(
                    viewModel = vm,
                    onTransactionEdit = {},
                    onNavigateBack = {},
                    onActionOverSelection = {},
                    onAddTransaction = {}
                )
            }
        }
        return recorder
    }

    private fun ComposeUiTest.pressReset(recorder: SnackbarRecorder) {
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithText(recorder.resetText).fetchSemanticsNodes().isNotEmpty()
        }
        waitForIdle()
        val shownBeforeReset = recorder.shownCount

        onNodeWithText(recorder.resetText).performClick()
        mainClock.advanceTimeBy(2_000)
        waitForIdle()

        onNodeWithText(recorder.resetText).assertDoesNotExist()
        assertEquals(shownBeforeReset, recorder.shownCount, "Snackbar should not be shown again after reset")
    }

    @Test
    fun rendersWithoutCrashWhenNoTransactionsExist() = runComposeUiTest {
        setScreen(createViewModel(savedStateOf()))
    }

    @Test
    fun resetClosesSearchAndClearsPattern() = runComposeUiTest {
        val savedState = savedStateOf("search" to "coffee")
        val recorder = setScreen(createViewModel(savedState))
        onNode(hasSetTextAction()).assertExists()

        pressReset(recorder)

        onNode(hasSetTextAction()).assertDoesNotExist()
        assertEquals("", savedState["search"])
    }

    @Test
    fun resetClearsBothSearchAndFilter() = runComposeUiTest {
        val savedState = savedStateOf(
            "search" to "coffee",
            "filter" to TransactionFilterModeEnum.ExcludeTransfers.name
        )
        val recorder = setScreen(createViewModel(savedState))

        pressReset(recorder)

        onNode(hasSetTextAction()).assertDoesNotExist()
        assertEquals("", savedState["search"])
        assertEquals(TransactionFilterModeEnum.None.name, savedState["filter"])
    }

    @Test
    fun resetClearsFilterOnly() = runComposeUiTest {
        val savedState = savedStateOf("filter" to TransactionFilterModeEnum.ExcludeTransfers.name)
        val recorder = setScreen(createViewModel(savedState))

        pressReset(recorder)

        assertEquals(TransactionFilterModeEnum.None.name, savedState["filter"])
    }
}
