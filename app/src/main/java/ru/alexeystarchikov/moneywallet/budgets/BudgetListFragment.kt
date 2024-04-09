package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.fragment.app.activityViewModels
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.budgets.presentation.BudgetsNavigation
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.util.UUID

@AndroidEntryPoint
class BudgetListFragment : ComposableFragmentBase() {
    private val mViewModel: BudgetsViewModel by activityViewModels()
    private val mEventsReceiver = EventsReceiver()

    @Composable
    override fun ComposableContent() {
        LaunchedEffect(LocalLifecycleOwner.current.lifecycle) {
            mEventsReceiver.unsubscribe()
            mEventsReceiver
//            .bindLifecycle(this)
                .subscribe<SyncNotification> {
                    if (it.tableName == "Budget")
                        mViewModel.triggerUpdate(it.tableName)
                }
        }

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
