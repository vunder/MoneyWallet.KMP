package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.BudgetDetailsScreen
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class BudgetDetailsScreenUITest {

    private fun buildViewModel(): BudgetDetailsViewModel {
        val budgetDaoMock = mock<BudgetDao> {
            every { getLive(any()) } returns flowOf(null)
        }
        val currencyRepoMock = mock<CurrencyRepository> {
            every { mainCurrency } returns MutableStateFlow(
                Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true)
            )
        }
        // autofill handles paging queries from the transaction dao without crashing
        val transactionDaoMock = mock<TransactionDao>(MockMode.autofill)
        val dbMock = mock<IMoneyWalletDatabase> {
            every { budgetDao } returns budgetDaoMock
            every { currencyRepo } returns currencyRepoMock
            every { transactionDao } returns transactionDaoMock
        }
        val transactionPrefsMock = mock<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns flowOf(false)
            every { groupTransactionsFlow } returns flowOf(false)
            every { dateFormatFlow } returns flowOf("dd/MM/yyyy")
            every { showTimeFlow } returns flowOf(false)
        }
        return BudgetDetailsViewModel(
            savedStateHandle = SavedStateHandle(),
            database = dbMock,
            preferenceAccessor = transactionPrefsMock,
            platform = mock<Platform>()
        )
    }

    @Test
    fun rendersWithoutCrashWhenBudgetIsNotFound() = runComposeUiTest {
        val viewModel = buildViewModel()

        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                BudgetDetailsScreen(
                    viewModel = viewModel,
                    onEdit = {},
                    onTransactionClick = {},
                    onGoBack = {}
                )
            }
        }
    }

}
