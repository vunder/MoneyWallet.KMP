package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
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
import ru.alexeystarchikov.moneywallet.transactions.application.TransactionsListViewModel
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class TransactionsListScreenUITest {

    @Test
    fun rendersWithoutCrashWhenNoTransactionsExist() = runComposeUiTest {
        val currency = Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true)

        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf(currency))
        }
        val transactionDaoMock = mock<TransactionDao> {
            every { getTransactionsDetails(any()) } returns EmptyPagingSource()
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

        val vm = TransactionsListViewModel(
            database = dbMock,
            savedStateHandle = SavedStateHandle().apply {
                set("review", KpiDrillDown.Total.wireName)
            },
            applicationPrefsAccessor = appPrefsMock,
            transactionPrefsAccessor = txPrefsMock,
            useCasesFactory = useCasesFactoryMock,
            widgetHelper = widgetHelperMock,
            platform = platformMock,
            crashLogger = mock<CrashLogger>(MockMode.autofill)
        )

        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                TransactionsListScreen(
                    viewModel = vm,
                    onTransactionEdit = {},
                    onNavigateBack = {},
                    onActionOverSelection = {},
                    onAddTransaction = {}
                )
            }
        }
    }
}
