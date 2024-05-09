package ru.alexeystarchikov.moneywallet.main_screen.budgets

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.BudgetDetailsScreen
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetDetailsViewModel
import java.util.UUID

@AndroidEntryPoint
class BudgetDetailsActivity : ComposableActivityBase() {
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun ScreenContent() {
        val viewModel = hiltViewModel<BudgetDetailsViewModel>()

        val budgetId = intent?.extras?.getUUID(EXTRA_BUDGET_ID) ?: emptyGuid()
        viewModel.setBudgetId(budgetId)

        BudgetDetailsScreen(
            viewModel = viewModel,
            onEdit = {},
            onTransactionClick = {},
            onGoBack = { onBackPressedDispatcher.onBackPressed() }
        )
    }

    companion object {
        private val EXTRA_BUDGET_ID = BudgetDetailsActivity::class.java.name + "BUDGET_ID"

        fun newIntent(packageContext: Context, budgetId: UUID): Intent {
            val intent = Intent(packageContext, BudgetDetailsActivity::class.java)
            intent.putUUID(EXTRA_BUDGET_ID, budgetId)
            return intent
        }
    }
}
