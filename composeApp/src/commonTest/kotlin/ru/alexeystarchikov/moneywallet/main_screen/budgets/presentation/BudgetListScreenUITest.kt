package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class BudgetListScreenUITest {

    private fun buildViewModel(): BudgetsViewModel {
        val budgetDaoMock = mock<BudgetDao> {
            every { allObservable } returns flowOf(emptyList())
        }
        val currencyRepoMock = mock<CurrencyRepository> {
            every { mainCurrency } returns MutableStateFlow(
                Currency(id = Uuid.random(), name = "US Dollar", isoCode = "USD", isMain = true)
            )
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { budgetDao } returns budgetDaoMock
            every { currencyRepo } returns currencyRepoMock
        }
        val appPrefsMock = mock<ApplicationPreferenceAccessor> {
            every { budgetsOrderFlow } returns flowOf(emptyList())
        }
        val transactionPrefsMock = mock<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns flowOf(false)
        }
        return BudgetsViewModel(
            database = dbMock,
            preferenceAccessor = appPrefsMock,
            platform = mock<Platform>(),
            transactionPreferences = transactionPrefsMock
        )
    }

    @Test
    fun rendersWithoutCrashWhenBudgetListIsEmpty() = runComposeUiTest {
        val viewModel = buildViewModel()

        setContent {
            CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
                val additionalActions =
                    remember { mutableStateMapOf<Int, @Composable (ColumnScope.() -> Unit)>() }
                BudgetListScreen(
                    viewModel = viewModel,
                    onDetails = {},
                    onAdd = {},
                    onEdit = {},
                    onDelete = { _, _ -> },
                    additionalActions = additionalActions,
                    onCloseMenu = {}
                )
            }
        }

        onNodeWithText("My Budget").assertDoesNotExist()
    }
}
