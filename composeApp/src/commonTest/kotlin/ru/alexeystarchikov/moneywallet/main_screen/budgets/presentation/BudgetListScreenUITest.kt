package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_add
import moneywallet.composeapp.generated.resources.budgets_completed_count
import moneywallet.composeapp.generated.resources.budgets_empty_add
import moneywallet.composeapp.generated.resources.budgets_empty_message
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list.BudgetListScreen
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class BudgetListScreenUITest {

    private fun buildViewModel(budgets: Flow<List<Budget>> = flowOf(emptyList())): BudgetsViewModel {
        val budgetDaoMock = mock<BudgetDao> {
            every { allObservable } returns budgets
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
            platform = mock<Platform>(MockMode.autofill),
            transactionPreferences = transactionPrefsMock
        )
    }

    private var added = 0

    @Composable
    private fun Screen(viewModel: BudgetsViewModel, showAddFab: Boolean = false) =
        CompositionLocalProvider(LocalSnackbarHostState provides SnackbarHostState()) {
            BudgetListScreen(
                viewModel = viewModel,
                onDetails = {},
                onEdit = {},
                onAdd = { added++ },
                showAddFab = showAddFab,
                onDelete = { _, _ -> },
                additionalActions = remember { mutableStateMapOf<Int, @Composable (ColumnScope.() -> Unit)>() },
                onCloseMenu = {}
            )
        }

    private fun oneTime(start: LocalDateTime, end: LocalDateTime) = Budget(
        id = Uuid.random(),
        name = "Trip",
        type = BudgetType.OneTime,
        balance = BigDecimal.ZERO,
        lastUpdate = currentLocalDateTime(),
        periodStart = start,
        periodEnd = end
    )

    @Test
    fun emptyStateExplainsBudgetsAndOpensEditor() = runComposeUiTest {
        val viewModel = buildViewModel()
        var message = ""
        var add = ""
        setContent {
            message = stringResource(Res.string.budgets_empty_message)
            add = stringResource(Res.string.budgets_empty_add)
            Screen(viewModel)
        }
        waitForIdle()

        onNodeWithText(message).assertIsDisplayed()
        onNodeWithText(add).performClick()

        assertEquals(1, added)
    }

    @Test
    fun emptyStateIsNotShownWhileBudgetsAreLoading() = runComposeUiTest {
        val viewModel = buildViewModel(budgets = MutableSharedFlow())
        setContent { Screen(viewModel) }
        waitForIdle()

        onNodeWithTag("budgets-empty").assertDoesNotExist()
    }

    @Test
    fun emptyStateIsNotShownWithOnlyCompletedBudgets() = runComposeUiTest {
        val viewModel = buildViewModel(
            flowOf(listOf(oneTime(LocalDateTime(2020, 5, 1, 0, 0), LocalDateTime(2020, 5, 11, 0, 0))))
        )
        var completed = ""
        setContent {
            completed = stringResource(Res.string.budgets_completed_count, 1)
            Screen(viewModel)
        }
        waitForIdle()

        onNodeWithText(completed).assertIsDisplayed()
        onNodeWithTag("budgets-empty").assertDoesNotExist()
    }

    @Test
    fun emptyStateIsNotShownWithOnlyUpcomingBudgets() = runComposeUiTest {
        val viewModel = buildViewModel(
            flowOf(listOf(oneTime(LocalDateTime(2099, 5, 1, 0, 0), LocalDateTime(2099, 5, 11, 0, 0))))
        )
        setContent { Screen(viewModel) }
        waitForIdle()

        onNodeWithText("Trip").assertIsDisplayed()
        onNodeWithTag("budgets-empty").assertDoesNotExist()
    }

    @Test
    fun addFabIsShownOnlyOnRequest() = runComposeUiTest {
        val viewModel = buildViewModel()
        var showAddFab by mutableStateOf(false)
        var add = ""
        setContent {
            add = stringResource(Res.string.budget_add)
            Screen(viewModel, showAddFab)
        }
        waitForIdle()

        onNodeWithContentDescription(add).assertDoesNotExist()
        showAddFab = true
        waitForIdle()
        onNodeWithContentDescription(add).assertIsDisplayed()
    }
}
