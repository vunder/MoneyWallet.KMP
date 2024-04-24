package ru.alexeystarchikov.moneywallet.main_screen.budgets

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.app.activityViewModels
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.BudgetsNavigation
import java.util.UUID

@AndroidEntryPoint
class BudgetListFragment : ComposableFragmentBase() {
    private val mViewModel: BudgetsViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        val navController = rememberNavController()
        BudgetsNavigation(
            modifier = Modifier.fillMaxSize(),
            navController = navController,
            viewModel = mViewModel,
            onNavigateBack = {
                if (!navController.popBackStack()) {
                    activity?.onBackPressedDispatcher?.onBackPressed()
                }
            }
        )
    }

    private fun delete(id: UUID, name: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.budget_delete_title)
            .setMessage(getString(R.string.budget_delete_message, name))
            .setCancelable(true)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.budget_delete_button_yes) { _, _ ->
                mViewModel.delete(id)
            }
            .show()
    }

    companion object {
        fun newInstance(): BudgetListFragment {
            val fragment = BudgetListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
