package ru.alexeystarchikov.moneywallet.dashboard

import android.content.DialogInterface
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
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.dialogs.SchedulePostponeDialogFragment
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.DashboardScreen
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.viewModels.ScheduledTransactionsViewModel
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class DashboardFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    @Inject
    lateinit var appPreferenceAccessor: ApplicationPreferenceAccessor

    private val mViewModel: DashboardViewModel by activityViewModels()
    private val mScheduleViewModel: ScheduledTransactionsViewModel by activityViewModels()
    private val mBudgetsViewModel: BudgetsViewModel by activityViewModels()
    private val _eventsReceiver = EventsReceiver()
    private val _notificationsFlow = MutableSharedFlow<String>(2)

    private var mBillingHelper: BillingHelper? = null
    private lateinit var sdf: SimpleDateFormat

    fun onNewIntent(intent: Intent?) = mBillingHelper?.onNewIntent(intent)

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        mBillingHelper?.onActivityResult(requestCode, data)
    }

    override fun onResume() {
        super.onResume()
        sdf = SimpleDateFormat(preferenceAccessor.dateFormat, Locale.getDefault())
    }

    @Composable
    override fun ComposableContent() {
        val budgets by mBudgetsViewModel.budgets.collectAsState()
        val filteredBudgets = remember(budgets) {
            val factor = BigDecimal.valueOf(0.7)
            budgets
                .filter { it.balance.abs() > it.limit.abs() * factor }
                .toImmutableList()
        }
        val schedules by mScheduleViewModel.schedules.collectAsState(initial = emptyList())
        val filteredSchedules = remember(schedules) {
            val calendar =
                Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
            calendar.add(Calendar.DATE, 3)
            schedules
                .filter { it.date.value < calendar.time }
                .toImmutableList()
        }
        val dashboardValues by mViewModel.totalValues.collectAsState()

        DashboardScreen(
            valuesState = dashboardValues,
            schedules = filteredSchedules,
            budgets = filteredBudgets,
            hasAccounts = mViewModel::noAccounts
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mViewModel.triggerDate()

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

//        binding.tilesView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
//            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
//                if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.buttonReviewAddTransaction.show()
//                super.onScrollStateChanged(recyclerView, newState)
//            }
//
//            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
//                if (dy > 0 || dy < 0 && _binding?.buttonReviewAddTransaction?.isShown == true) _binding?.buttonReviewAddTransaction?.hide()
//            }
//        })

//        val scrollFlow = MutableStateFlow(binding.scroll.scrollY)
//        binding.scroll.setOnScrollChangeListener { _, _, scrollY, _, _ ->
//            scrollFlow.tryEmit(scrollY)
//        }
//
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.CREATED) {
//                launch {
//                    scrollFlow.collect { _binding?.buttonReviewAddTransaction?.hide() }
//                }
//                launch {
//                    scrollFlow.debounce(500.milliseconds)
//                        .collect { _binding?.buttonReviewAddTransaction?.show() }
//                }
//
//                launch {
//                    _notificationsFlow.filter { it == "ScheduledTransaction" }
//                        .flatMapLatest { mScheduleViewModel.schedule }
//                        .map {
//                            val calendar =
//                                Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
//                            calendar.add(Calendar.DATE, 3)
//                            it.filter { i -> i.transaction.nextPayDate < calendar.time }
//                        }
//                        .filter { ::mScheduleAdapter.isInitialized }
//                        .collect {
//                            binding.scheduleTitle.visibility =
//                                if (it.isNotEmpty()) View.VISIBLE else View.GONE
//                            mScheduleAdapter.submitList(it)
//                            if (it.isEmpty()) {
//                                Log.d("dashboard", "_scheduleInitFlow with empty list")
//                            }
//                            _notificationsFlow.emit("Budget")
//                        }
//                }
//
//                launch {
//                    _notificationsFlow.filter { it == "Budget" }
//                        .flatMapLatest {
//                            mBudgetsViewModel.allBudgets.onEach {
//                                Log.d(
//                                    "dashboard",
//                                    "mBudgetsViewModel.budgets"
//                                )
//                            }
//                        }
//                        .map {
//                            it.filter { b ->
//                                (b.balance
//                                    ?: BigDecimal.ZERO).abs() > b.limit.abs() * BigDecimal.valueOf(
//                                    0.7
//                                )
//                            }
//                        }
//                        .filter { ::mBudgetsAdapter.isInitialized }
//                        .collect {
//                            binding.budgetsTitle.visibility =
//                                if (it.isNotEmpty()) View.VISIBLE else View.GONE
//                            mBudgetsAdapter.submitList(it)
//                            if (it.isEmpty()) {
//                                Log.d("dashboard", "_budgetsInitFlow with empty list")
//                            }
//                        }
//                }
//            }
//        }

        _eventsReceiver
//            .bindLifecycle(this)
            .subscribe<SyncNotification> { notification ->
                _notificationsFlow.emit(notification.tableName)
            }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_dashboard, menu)
        menu.findItem(R.id.dashboard_scan_qr_code)?.isVisible = preferenceAccessor.showQrScanIcon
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

        if (mViewModel.noAccounts()) {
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

    private fun execute(transaction: ScheduledTransactionDetails) {
        if (preferenceAccessor.scheduledTransactionExecution) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.schedule_execute_title)
                .setMessage(
                    String.format(
                        getString(R.string.schedule_execute_message),
                        sdf.format(transaction.transaction.nextPayDate),
                        transaction.currency?.amountToText(transaction.transaction.amount)
                    )
                )
                .setNegativeButton(R.string.dialog_no, null)
                .setPositiveButton(R.string.schedule_execute) { _: DialogInterface?, _: Int ->
                    mScheduleViewModel.execute(requireContext(), transaction)
                }
                .show()
        } else {
            mScheduleViewModel.execute(requireContext(), transaction)
        }
    }

    private fun skip(transaction: ScheduledTransactionDetails) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.schedule_skip_title)
            .setMessage(
                String.format(
                    getString(R.string.schedule_skip_message),
                    sdf.format(transaction.transaction.nextPayDate),
                    transaction.currency?.amountToText(transaction.transaction.amount)
                )
            )
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.schedule_skip) { _: DialogInterface?, _: Int ->
                mScheduleViewModel.skip(transaction)
            }
            .show()
    }

    private fun postpone(transaction: ScheduledTransactionDetails) {
        val dialog = SchedulePostponeDialogFragment.newInstance(transaction.transaction.nextPayDate)
        dialog.setListener { date ->
            if (date.before(transaction.transaction.nextPayDate)) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.schedule_postpone_wrong_date_title)
                    .setMessage(R.string.schedule_postpone_wrong_date_message)
                    .show()
            } else {
                mScheduleViewModel.postpone(transaction, date)
            }
        }
        dialog.show(requireActivity().supportFragmentManager, "SchedulePostponeDialog")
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
