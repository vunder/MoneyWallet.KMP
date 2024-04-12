package ru.alexeystarchikov.moneywallet.dashboard

import android.animation.ValueAnimator
import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import com.google.android.material.textview.MaterialTextView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.budgets.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.FragmentDashboardBinding
import ru.alexeystarchikov.moneywallet.dialogs.SchedulePostponeDialogFragment
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.DashboardScreen
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.viewModels.ScheduledTransactionsViewModel
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class DashboardFragment : ComposableFragmentBase(), OnSharedPreferenceChangeListener, MenuProvider {
    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    @Inject
    lateinit var appPreferenceAccessor: ApplicationPreferenceAccessor

    private val mViewModel: DashboardViewModel by activityViewModels()
    private val mScheduleViewModel: ScheduledTransactionsViewModel by activityViewModels()
    private val mBudgetsViewModel: BudgetsViewModel by activityViewModels()
    private val _eventsReceiver = EventsReceiver()
    private val _notificationsFlow = MutableSharedFlow<String>(2)

    private val mPreferencesChannel = Channel<String>()
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private var mBillingHelper: BillingHelper? = null
    private lateinit var mScheduleAdapter: DashboardScheduleAdapter
    private lateinit var mBudgetsAdapter: DashboardBudgetsAdapter
    private lateinit var sdf: SimpleDateFormat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                            mViewModel.raiseChanges()
                        }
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
        sdf = SimpleDateFormat(preferenceAccessor.dateFormat, Locale.getDefault())
    }

    override fun onDestroy() {
        super.onDestroy()
        mPreferencesChannel.close()
        PreferenceManager.getDefaultSharedPreferences(requireContext())
            .unregisterOnSharedPreferenceChangeListener(this)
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
        val showAnnualValues by mViewModel.showAnnualValues.collectAsState()

        DashboardScreen(
            showAnnualValues = showAnnualValues,
            schedules = filteredSchedules,
            budgets = filteredBudgets
        )
    }

//    override fun onCreateView(
//        inflater: LayoutInflater, container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        // Inflate the layout for this fragment
//        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
//
//        updateYearlyCardsVisibility()
//
//        binding.cards.dailyIncomeCard.setOnClickListener {
//            startActivity(TransactionListActivity.newIntent(requireContext(), ReviewType.DayIncome))
//        }
//        binding.cards.dailyExpenseCard.setOnClickListener {
//            startActivity(
//                TransactionListActivity.newIntent(
//                    requireContext(),
//                    ReviewType.DayExpense
//                )
//            )
//        }
//        binding.cards.weeklyIncomeCard.setOnClickListener {
//            startActivity(
//                TransactionListActivity.newIntent(
//                    requireContext(),
//                    ReviewType.WeekIncome
//                )
//            )
//        }
//        binding.cards.weeklyExpenseCard.setOnClickListener {
//            startActivity(
//                TransactionListActivity.newIntent(
//                    requireContext(),
//                    ReviewType.WeekExpense
//                )
//            )
//        }
//        binding.cards.monthlyIncomeCard.setOnClickListener {
//            startActivity(
//                TransactionListActivity.newIntent(
//                    requireContext(),
//                    ReviewType.MonthIncome
//                )
//            )
//        }
//        binding.cards.monthlyExpenseCard.setOnClickListener {
//            startActivity(
//                TransactionListActivity.newIntent(
//                    requireContext(),
//                    ReviewType.MonthExpense
//                )
//            )
//        }
//        binding.cards.yearlyIncomeCard.setOnClickListener {
//            startActivity(
//                TransactionListActivity.newIntent(
//                    requireContext(),
//                    ReviewType.YearIncome
//                )
//            )
//        }
//        binding.cards.yearlyExpenseCard.setOnClickListener {
//            startActivity(
//                TransactionListActivity.newIntent(
//                    requireContext(),
//                    ReviewType.YearExpense
//                )
//            )
//        }
//        binding.cards.totalBalanceCard.setOnClickListener {
//            startActivity(TransactionListActivity.newIntent(requireContext(), ReviewType.Total))
//        }
//        binding.buttonReviewAddTransaction.setOnClickListener {
//            if (mViewModel.noAccounts()) {
//                AlertDialog.Builder(requireContext())
//                    .setTitle(R.string.transaction_create_title)
//                    .setMessage(R.string.transaction_cannot_create_without_accounts)
//                    .setPositiveButton(R.string.dialog_ok, null)
//                    .show()
//                return@setOnClickListener
//            }
//
//            val transactionIntent = TransactionActivity.newIntent(requireContext())
//            startActivity(transactionIntent)
//        }
//        binding.buttonReviewAddTransaction.setOnLongClickListener {
//            return@setOnLongClickListener if (Locale.getDefault().language.lowercase()
//                    .startsWith("ru")
//            )
//                startQrScanFlow()
//            else
//                false
//        }
//
//        return binding.root
//    }

    private fun updateYearlyCardsVisibility() {
        _binding?.cards?.yearlyLayout?.visibility =
            if (appPreferenceAccessor.yearlyDashboardValues)
                View.VISIBLE
            else
                View.GONE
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
//            launch {
//                mViewModel.changes.take(1).collect {
//                    _notificationsFlow.tryEmit("ScheduledTransaction")
//                }
//            }
//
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
//                    mViewModel.changes.collect {
//                        val preferences =
//                            PreferenceManager.getDefaultSharedPreferences(requireContext())
//                        mViewModel.updateValues(preferences)
//                        mViewModel.readValues(preferences)
//                        //Reassigning values to avoid animation at startup
//                        mViewModel.resetChanges()
//                        _notificationsFlow.tryEmit("ScheduledTransaction")
//                    }
//                }
//
//                launch {
//                    mViewModel.changes.collect {
//                        val calendar = Calendar.getInstance(Locale.getDefault())
//                        val dailyText =
//                            SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.time)
//                        val weeklyText = String.format(
//                            Locale.getDefault(),
//                            getString(R.string.review_week_text),
//                            calendar[Calendar.WEEK_OF_YEAR]
//                        )
//                        val monthlyText =
//                            SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.time)
//                        val yearlyText =
//                            SimpleDateFormat("yyyy", Locale.getDefault()).format(calendar.time)
//
//                        binding.cards.dailyIncomeTitle.text = dailyText
//                        binding.cards.dailyExpenseTitle.text = dailyText
//                        binding.cards.weeklyIncomeTitle.text = weeklyText
//                        binding.cards.weeklyExpenseTitle.text = weeklyText
//                        binding.cards.monthlyIncomeTitle.text = monthlyText
//                        binding.cards.monthlyExpenseTitle.text = monthlyText
//                        binding.cards.yearlyIncomeTitle.text = yearlyText
//                        binding.cards.yearlyExpenseTitle.text = yearlyText
//                    }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.dailyIncome) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.dailyIncomeValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.dailyExpense) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.dailyExpenseValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.weeklyIncome) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.weeklyIncomeValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.weeklyExpense) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.weeklyExpenseValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.monthlyIncome) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.monthlyIncomeValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.monthlyExpense) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.monthlyExpenseValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.yearlyIncome) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.yearlyIncomeValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.yearlyExpense) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.yearlyExpenseValue)
//                        }
//                }
//
//                launch {
//                    combine(mViewModel.changes, mViewModel.totalBalance) { p1, p2 -> p1 to p2 }
//                        .collect { (currency, value) ->
//                            animateValueChange(value, currency, binding.cards.totalBalanceValue)
//                        }
//                }
//
//                launch {
//                    mViewModel.mainCurrency.collect {
//                        // Schedule
//                        mScheduleAdapter = DashboardScheduleAdapter(
//                            preferenceAccessor.dateFormat,
//                            { details ->
//                                requireActivity().supportFragmentManager.let {
//                                    ScheduledTransactionMenuBottomSheetFragment.newInstance(details)
//                                        .apply {
//                                            onExecute = ::execute
//                                            onEditAndExecute = ::editAndExecute
//                                            onSkip = ::skip
//                                            onPostpone = ::postpone
//                                            show(it, tag)
//                                        }
//                                }
//                            },
//                            { id ->
//                                startActivity(
//                                    ScheduledTransactionHistoryActivity.newIntent(
//                                        requireContext(),
//                                        id
//                                    )
//                                )
//                            }
//                        )
//                        binding.schedule.adapter = mScheduleAdapter
//
//                        // Budgets
//                        mBudgetsAdapter = DashboardBudgetsAdapter(it) { view, budget ->
//                            val intent =
//                                BudgetDetailsActivity.newIntent(requireContext(), budget.id)
//                            // defining transition animation
//                            val activityOptions =
//                                ActivityOptionsCompat.makeSceneTransitionAnimation(
//                                    requireActivity(),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_name),
//                                        "name"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_balance),
//                                        "balance"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_percent),
//                                        "percent"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_progress),
//                                        "progress"
//                                    ),
//                                )
//                            startActivity(intent, activityOptions.toBundle())
//                        }
//                        binding.budgets.adapter = mBudgetsAdapter
//                    }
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

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        if (key.isNullOrBlank())
            return

        if (key.startsWith("review_") && (key.endsWith("_income") || key.endsWith("_expense") || key.endsWith(
                "_balance"
            ))
        ) {
            lifecycleScope.launch { mPreferencesChannel.send(key) }
        } else if (key == PreferencesHelper.SHOW_YEARLY_VALUES_ON_DASHBOARD) {
            updateYearlyCardsVisibility()
        }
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

    private fun animateValueChange(value: History, currency: Currency, textView: MaterialTextView) {
        if (!value.init) {
            val interpolator = DecelerateInterpolator()
            val animator = ValueAnimator.ofFloat(value.previous.toFloat(), value.current.toFloat())
            animator.duration = 500
            animator.interpolator = interpolator
            animator.addUpdateListener { valueAnimator: ValueAnimator ->
                val f = valueAnimator.animatedValue as Float
                if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f))
                    textView.text = currency.amountToText(BigDecimal.valueOf(f.toDouble()))
            }
            animator.start()
        } else
            textView.text = currency.amountToText(value.current)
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
