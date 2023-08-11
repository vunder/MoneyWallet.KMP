package ru.alexeystarchikov.moneywallet

import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.view.*
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityOptionsCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.budgets.BudgetDetailsActivity
import ru.alexeystarchikov.moneywallet.budgets.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.dashboard.DashboardBudgetsAdapter
import ru.alexeystarchikov.moneywallet.dashboard.DashboardScheduleAdapter
import ru.alexeystarchikov.moneywallet.dashboard.TitleAdapter
import ru.alexeystarchikov.moneywallet.databinding.FragmentDashboardBinding
import ru.alexeystarchikov.moneywallet.dialogs.SchedulePostponeDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.recyclerView.dashboard.TileType
import ru.alexeystarchikov.moneywallet.recyclerView.dashboard.TilesAdapter
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.ScheduledTransactionHistoryActivity
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.viewModels.DashboardViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ScheduledTransactionsViewModel
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.min

@AndroidEntryPoint
class DashboardFragment : FragmentBase(), OnSharedPreferenceChangeListener, MenuProvider {
    private val mViewModel: DashboardViewModel by activityViewModels()
    private val mScheduleViewModel: ScheduledTransactionsViewModel by activityViewModels()
    private val mBudgetsViewModel: BudgetsViewModel by activityViewModels()
    private val _eventsReceiver = EventsReceiver()
    private val _notificationsFlow = MutableSharedFlow<String>(2)
    private val _reviewInitFlow = MutableStateFlow(false)
    private val _scheduleInitFlow = MutableStateFlow(false)
    private val _budgetsInitFlow = MutableStateFlow(false)

    private var mCurrency: Currency? = null
    private val mPreferencesChannel = Channel<String>()
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private var mBillingHelper: BillingHelper? = null
    private val mTilesAdapter: TilesAdapter = TilesAdapter()
    private lateinit var mScheduleTitleAdapter: TitleAdapter
    private lateinit var mScheduleAdapter: DashboardScheduleAdapter
    private lateinit var mBudgetsTitleAdapter: TitleAdapter
    private lateinit var mBudgetsAdapter: DashboardBudgetsAdapter
    private val mAdapter = ConcatAdapter(mTilesAdapter)
    private lateinit var sdf: SimpleDateFormat
    private val _reviewObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            Log.d(
                "dashboard",
                "_reviewObserver onItemRangeInserted positionStart=$positionStart itemCount=$itemCount"
            )
            _reviewInitFlow.update { true }
            _notificationsFlow.tryEmit("ScheduledTransaction")
//            mTilesAdapter.unregisterAdapterDataObserver(this)
        }
    }
    private val _scheduleObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            Log.d(
                "dashboard",
                "_scheduleObserver onItemRangeInserted positionStart=$positionStart itemCount=$itemCount"
            )
            if (itemCount > 0)
                _scheduleInitFlow.update { true }
//            mScheduleAdapter.unregisterAdapterDataObserver(this)
        }
    }
    private val _budgetsObserver = object : RecyclerView.AdapterDataObserver() {
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            Log.d(
                "dashboard",
                "_budgetsObserver onItemRangeInserted positionStart=$positionStart itemCount=$itemCount"
            )
            if (itemCount > 0)
                _budgetsInitFlow.update { true }
//            mBudgetsAdapter.unregisterAdapterDataObserver(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mTilesAdapter.registerAdapterDataObserver(_reviewObserver)
        PreferenceManager.getDefaultSharedPreferences(requireContext())
            .registerOnSharedPreferenceChangeListener(this)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mPreferencesChannel.receiveAsFlow()
                    .debounce(800)
                    .flowOn(Dispatchers.Main)
                    .filter { context != null }
                    .collect {
                        val preferences =
                            PreferenceManager.getDefaultSharedPreferences(requireContext())
                        if (preferences.contains("review_total_balance")) {
                            mViewModel.readValues(preferences)
                        } else {
                            mViewModel.updateValues(preferences)
                        }
                        updateView()
                    }
            }
        }
    }

    fun onNewIntent(intent: Intent?) = mBillingHelper?.onNewIntent(intent)

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        mBillingHelper?.onActivityResult(requestCode, data)
    }

    override fun onResume() {
        super.onResume()
        sdf = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(requireContext()),
            Locale.getDefault()
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        mPreferencesChannel.close()
        PreferenceManager.getDefaultSharedPreferences(requireContext())
            .unregisterOnSharedPreferenceChangeListener(this)
    }

    private fun updateView() {
        if (mCurrency == null)
            return

        val calendar = Calendar.getInstance(Locale.getDefault())
        val daily = SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.time)
        val weekly = String.format(
            Locale.getDefault(),
            getString(R.string.review_week_text),
            calendar[Calendar.WEEK_OF_YEAR]
        )
        val monthly = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)

        mTilesAdapter.setData(
            mapOf(
                TileType.DailyIncome to daily,
                TileType.DailyExpense to daily,
                TileType.WeeklyIncome to weekly,
                TileType.WeeklyExpense to weekly,
                TileType.MonthlyIncome to monthly,
                TileType.MonthlyExpense to monthly,
            ),
            mapOf(
                TileType.DailyIncome to Pair(mViewModel.mDayIncomeOld, mViewModel.mDayIncome),
                TileType.DailyExpense to Pair(mViewModel.mDayExpenseOld, mViewModel.mDayExpense),
                TileType.WeeklyIncome to Pair(mViewModel.mWeekIncomeOld, mViewModel.mWeekIncome),
                TileType.WeeklyExpense to Pair(mViewModel.mWeekExpenseOld, mViewModel.mWeekExpense),
                TileType.MonthlyIncome to Pair(mViewModel.mMonthIncomeOld, mViewModel.mMonthIncome),
                TileType.MonthlyExpense to Pair(
                    mViewModel.mMonthExpenseOld,
                    mViewModel.mMonthExpense
                ),
                TileType.TotalBalance to Pair(
                    mViewModel.mTotalBalanceOld,
                    mViewModel.mTotalBalance
                ),
            ),
            mCurrency!!
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)

        binding.buttonReviewAddTransaction.setOnClickListener {
            if (mViewModel.noAccounts()) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_create_title)
                    .setMessage(R.string.transaction_cannot_create_without_accounts)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
                return@setOnClickListener
            }

            val transactionIntent = TransactionActivity.newIntent(requireContext())
            startActivity(transactionIntent)
        }
        binding.buttonReviewAddTransaction.setOnLongClickListener {
            return@setOnLongClickListener if (Locale.getDefault().language.lowercase()
                    .startsWith("ru")
            )
                startQrScanFlow()
            else
                false
        }

        return binding.root
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        updateTilesLayout(newConfig.orientation)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mViewModel.triggerDate()

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

        updateTilesLayout(this.resources.configuration.orientation)

        binding.tilesView.adapter = mAdapter
        binding.tilesView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.buttonReviewAddTransaction.show()
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && _binding?.buttonReviewAddTransaction?.isShown == true) _binding?.buttonReviewAddTransaction?.hide()
            }
        })

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                launch {
                    mViewModel.changes.collect {
                        mCurrency = it
                        mCurrency?.setPreserveDecimals(
                            PreferencesHelper.getPreserveDecimals(requireContext())
                        )
                        val preferences =
                            PreferenceManager.getDefaultSharedPreferences(requireContext())
                        mViewModel.updateValues(preferences)
                        mViewModel.readValues(preferences)
                        //Reassigning values to avoid animation at startup
                        mViewModel.resetChanges()
                        updateView()
                    }
                }

                launch {
                    mViewModel.mainCurrency.collect {
                        // Schedule
                        if (::mScheduleTitleAdapter.isInitialized)
                            mAdapter.removeAdapter(mScheduleTitleAdapter)
                        if (::mScheduleAdapter.isInitialized)
                            mAdapter.removeAdapter(mScheduleAdapter)
                        mScheduleTitleAdapter = TitleAdapter(getString(R.string.title_schedule))
                        mAdapter.addAdapter(1, mScheduleTitleAdapter)
                        mScheduleAdapter = DashboardScheduleAdapter(
                            PreferencesHelper.getTransactionDateFormat(requireContext()),
                            { details ->
                                requireActivity().supportFragmentManager.let {
                                    ScheduledTransactionMenuBottomSheetFragment.newInstance(details)
                                        .apply {
                                            onExecute = ::execute
                                            onEditAndExecute = ::editAndExecute
                                            onSkip = ::skip
                                            onPostpone = ::postpone
                                            show(it, tag)
                                        }
                                }
                            },
                            { id ->
                                startActivity(
                                    ScheduledTransactionHistoryActivity.newIntent(
                                        requireContext(),
                                        id
                                    )
                                )
                            }
                        )
                        mScheduleAdapter.registerAdapterDataObserver(_scheduleObserver)
                        mAdapter.addAdapter(2, mScheduleAdapter)

                        // Budgets
                        if (::mBudgetsTitleAdapter.isInitialized)
                            mAdapter.removeAdapter(mBudgetsTitleAdapter)
                        if (::mBudgetsAdapter.isInitialized)
                            mAdapter.removeAdapter(mBudgetsAdapter)
                        mBudgetsTitleAdapter = TitleAdapter(getString(R.string.title_budgets))
                        mAdapter.addAdapter(
                            min(3, mAdapter.adapters.size),
                            mBudgetsTitleAdapter
                        )
                        mBudgetsAdapter = DashboardBudgetsAdapter(it) { view, budget ->
                            val intent =
                                BudgetDetailsActivity.newIntent(requireContext(), budget.id)
                            // defining transition animation
                            val activityOptions =
                                ActivityOptionsCompat.makeSceneTransitionAnimation(
                                    requireActivity(),
                                    androidx.core.util.Pair(
                                        view.findViewById(R.id.budget_name),
                                        "name"
                                    ),
                                    androidx.core.util.Pair(
                                        view.findViewById(R.id.budget_balance),
                                        "balance"
                                    ),
                                    androidx.core.util.Pair(
                                        view.findViewById(R.id.budget_percent),
                                        "percent"
                                    ),
                                    androidx.core.util.Pair(
                                        view.findViewById(R.id.budget_progress),
                                        "progress"
                                    ),
                                )
                            startActivity(intent, activityOptions.toBundle())
                        }
                        mBudgetsAdapter.registerAdapterDataObserver(_budgetsObserver)
                        mAdapter.addAdapter(min(4, mAdapter.adapters.size), mBudgetsAdapter)
                    }
                }

                launch {
                    _notificationsFlow.filter { it == "ScheduledTransaction" }
                        .flatMapLatest { mScheduleViewModel.schedule }
                        .map {
                            val calendar =
                                Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
                            calendar.add(Calendar.DATE, 3)
                            it.filter { i -> i.transaction.nextPayDate < calendar.time }
                        }
                        .onEach {
                            val preserveDecimals =
                                PreferencesHelper.getPreserveDecimals(requireContext())
                            it.forEach { i -> i.currency?.setPreserveDecimals(preserveDecimals) }
                        }
                        .filter { ::mScheduleAdapter.isInitialized }
                        .collect {
                            mScheduleTitleAdapter.setItems(it.isNotEmpty())
                            mScheduleAdapter.submitList(it)
                            if (it.isEmpty()) {
                                Log.d("dashboard", "_scheduleInitFlow with empty list")
                                _scheduleInitFlow.update { true }
                            }
                            _notificationsFlow.emit("Budget")
                        }
                }

                launch {
                    _notificationsFlow.filter { it == "Budget" }
                        .flatMapLatest {
                            mBudgetsViewModel.budgets.onEach {
                                Log.d(
                                    "dashboard",
                                    "mBudgetsViewModel.budgets"
                                )
                            }
                        }
                        .map {
                            it.filter { b ->
                                (b.balance
                                    ?: BigDecimal.ZERO).abs() > b.limit.abs() * BigDecimal.valueOf(
                                    0.7
                                )
                            }
                        }
                        .filter { ::mBudgetsAdapter.isInitialized }
                        .collect {
                            mBudgetsTitleAdapter.setItems(it.isNotEmpty())
                            mBudgetsAdapter.submitList(it)
                            if (it.isEmpty()) {
                                Log.d("dashboard", "_budgetsInitFlow with empty list")
                                _budgetsInitFlow.update { true }
                            }
                        }
                }

                launch {
                    combine(
                        _reviewInitFlow,
                        _scheduleInitFlow,
                        _budgetsInitFlow
                    ) { i1, i2, i3 -> i1 && i2 && i3 }
                        .filter { it }
                        .take(1)
                        .collect {
                            _binding?.tilesView?.layoutManager?.scrollToPosition(0)
                        }
                }
            }
        }

        _eventsReceiver
//            .bindLifecycle(this)
            .subscribe<SyncNotification> { notification ->
                _notificationsFlow.emit(notification.tableName)
            }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_dashboard, menu)
        menu.findItem(R.id.dashboard_scan_qr_code)?.isVisible =
            PreferencesHelper.isQrCodeScanVisible(requireContext())
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.dashboard_scan_qr_code) {
            startQrScanFlow()
        }

        return true
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        if (key.startsWith("review_") && (key.endsWith("_income") || key.endsWith("_expense") || key.endsWith(
                "_balance"
            ))
        ) {
            lifecycleScope.launch { mPreferencesChannel.send(key) }
        }
    }

    private fun updateTilesLayout(orientation: Int) {
        binding.tilesView.layoutManager = GridLayoutManager(
            requireContext(),
            if (orientation == Configuration.ORIENTATION_PORTRAIT) 2 else 2,
            if (orientation == Configuration.ORIENTATION_PORTRAIT) GridLayoutManager.VERTICAL else GridLayoutManager.HORIZONTAL,
            false
        ).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    if (position >= 6)
                        return 2
                    return 1
                }
            }
        }
    }

    private fun startQrScanFlow(): Boolean {
        if (!PreferencesHelper.isProVersion(requireContext())) {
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
        val confirmExecution = PreferenceManager.getDefaultSharedPreferences(requireContext())
            .getBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, true)
        if (confirmExecution) {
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

    private fun editAndExecute(transaction: ScheduledTransactionDetails) {
        val transactionIntent =
            TransactionActivity.newScheduleExecuteIntent(
                requireContext(),
                transaction.transaction.id
            )
        startActivity(transactionIntent)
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
