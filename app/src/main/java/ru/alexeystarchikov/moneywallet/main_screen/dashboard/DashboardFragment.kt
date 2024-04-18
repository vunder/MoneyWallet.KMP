package ru.alexeystarchikov.moneywallet.main_screen.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.budgets.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.DashboardScreen
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.viewModels.ScheduledTransactionsViewModel
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class DashboardFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    @Inject
    lateinit var transactionPreferenceAccessor: TransactionPreferenceAccessor

    private val viewModel: DashboardViewModel by activityViewModels()
    private val scheduleViewModel: ScheduledTransactionsViewModel by activityViewModels()
    private val budgetsViewModel: BudgetsViewModel by activityViewModels()
    private val _eventsReceiver = EventsReceiver()
    private val _notificationsFlow = MutableSharedFlow<String>(2)

    private var mBillingHelper: BillingHelper? = null

    fun onNewIntent(intent: Intent?) = mBillingHelper?.onNewIntent(intent)

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        mBillingHelper?.onActivityResult(requestCode, data)
    }

    @Composable
    override fun ComposableContent() {
        val budgets by budgetsViewModel.budgets.collectAsState()
        val filteredBudgets = remember(budgets) {
            val factor = BigDecimal.valueOf(0.7)
            budgets
                .filter { it.balance.abs() > it.limit.abs() * factor }
                .toImmutableList()
        }
        val schedules by scheduleViewModel.schedules.collectAsState(initial = emptyList())
        val filteredSchedules = remember(schedules) {
            val calendar =
                Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
            calendar.add(Calendar.DATE, 3)
            schedules
                .filter { it.date.value < calendar.time }
                .toImmutableList()
        }
        val dashboardValues by viewModel.totalValues.collectAsState()

        DashboardScreen(
            valuesState = dashboardValues,
            schedules = filteredSchedules,
            budgets = filteredBudgets,
            hasAccounts = viewModel::noAccounts,
            needAskScheduleExecution = viewModel::needAskScheduleExecution,
            executeSchedule = scheduleViewModel::execute,
            skipSchedule = scheduleViewModel::skip,
            postponeSchedule = scheduleViewModel::postpone
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.triggerDate()

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

        _eventsReceiver
//            .bindLifecycle(this)
            .subscribe<SyncNotification> { notification ->
                _notificationsFlow.emit(notification.tableName)
                scheduleViewModel.notify(notification.tableName)
                budgetsViewModel.notify(notification.tableName)
            }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_dashboard, menu)
        menu.findItem(R.id.dashboard_scan_qr_code)?.isVisible = transactionPreferenceAccessor.showQrScanIcon
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.dashboard_scan_qr_code) {
            startQrScanFlow()
        }

        return true
    }

    private fun startQrScanFlow(): Boolean {
        if (!preferenceAccessor.isProVersion) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.prefs_purchase_unlock_title)
                .setMessage(R.string.qrcode_not_available_in_free_version)
                .setPositiveButton(R.string.dialog_purchase) { _, _ ->
                    mBillingHelper = BillingHelper(requireActivity())
                        .setOnPurchaseListener {
                            PreferencesHelper.fulfillProVersion(requireContext(), it)
                            if (it) startScanQrCode(requireActivity())
                            mBillingHelper = null
                        }
                        .also { it.purchaseProVersion() }
                }
                .setNegativeButton(R.string.dialog_no, null)
                .show()
            return false
        }

        if (viewModel.noAccounts()) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.transaction_create_title)
                .setMessage(R.string.transaction_cannot_create_without_accounts)
                .setPositiveButton(R.string.dialog_ok, null)
                .show()
            return false
        }

        startScanQrCode(requireActivity())

        return true
    }

    companion object {
        fun newInstance(): DashboardFragment {
            val fragment = DashboardFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
