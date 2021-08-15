package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.*
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.*
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newScheduleExecuteIntent
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newScheduledIntent
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentScheduledTransactionsBinding
import ru.alexeystarchikov.moneywallet.dialogs.SchedulePostponeDialogFragment
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.ScanQRCodeLifecycleObserver
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.processScanResult
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions.ScheduleTransactionItem
import ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions.ScheduledTransactionAdapter
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class ScheduledTransactionListFragment : Fragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    private var _binding: FragmentScheduledTransactionsBinding? = null
    private val binding get() = _binding!!
    private var mAdapter: ScheduledTransactionAdapter? = null
    private var observer: ScanQRCodeLifecycleObserver? = null
    private val contract =
        registerForActivityResult<Int, String>(ScheduleEditActivityContract()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        observer = ScanQRCodeLifecycleObserver(
            requireActivity().activityResultRegistry
        ) { result: ActivityResult ->
            processScanResult(
                requireActivity(),
                result.resultCode,
                result.data
            )
        }
        lifecycle.addObserver(observer!!)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScheduledTransactionsBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true)

        // Inflate the layout for this fragment
        binding.scheduledTransactionRecyclerView.addOnScrollListener(object :
            RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.buttonAdd.show()
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && _binding?.buttonAdd?.isShown == true) _binding?.buttonAdd?.hide()
            }
        })
        binding.buttonAdd.inflate(R.menu.menu_scheduled_transaction_add_action)
        binding.buttonAdd.setOnActionSelectedListener { actionItem: SpeedDialActionItem ->
            if (!mDatabase.accountDao.hasItems()) {
                if (context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_create_title)
                        .setMessage(R.string.transaction_cannot_create_without_accounts)
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show()
                }
                return@setOnActionSelectedListener false
            }
            when (actionItem.id) {
                R.id.add_scheduled_transaction -> {
                    val scheduledTransactionIntent = newScheduledIntent(context, 0)
                    startActivity(scheduledTransactionIntent)
                }
                R.id.add_transaction -> {
                    val transactionIntent = newIntent(context)
                    startActivity(transactionIntent)
                }
                R.id.scan_qrcode -> observer!!.scan()
            }
            false
        }

        lifecycleScope.launchWhenStarted {
            mDatabase.currencyDao.mainCurrency()
                .collect {
                    val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
                    it.setPreserveDecimals(preserveDecimals)
                    mAdapter = ScheduledTransactionAdapter(
                        mDatabase,
                        it,
                        PreferencesHelper.getTransactionDateFormat(
                            PreferenceManager.getDefaultSharedPreferences(
                                requireContext()
                            )
                        )
                    ) { id -> contract.launch(id) }
                    binding.scheduledTransactionRecyclerView.apply {
                        layoutManager =
                            StickyLayoutManager(context, mAdapter).apply { elevateHeaders(true) }
                        adapter = mAdapter
                    }
                }
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launchWhenStarted {
            val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
            mDatabase.scheduledTransactionDao
                .liveScheduleDetails
                .flatMapMerge {
                    mDatabase.scheduledTransactionDao.liveScheduleTransferDetails
                        .map { d1 -> Pair(it, d1) }
                }
                .map { pair ->
                    pair.first
                        .filter { it.otherTransaction != null }
                        .forEach { item ->
                            pair.second.firstOrNull { o -> o.transaction.otherTransactionId == item.transaction.id }
                                ?.let { otherItem ->
                                    item.otherAccount = otherItem.account
                                    item.otherReceiver = otherItem.receiver
                                    item.otherCategory = otherItem.category
                                    item.otherProject = otherItem.project
                                }
                        }
                    pair.first
                }
                .flatMapMerge { list ->
                    mDatabase.currencyDao.observeAll()
                        .flatMapMerge { currencies ->
                            mDatabase.currencyRateDao.latestRates()
                                .map { rates -> Pair(currencies, rates) }
                        }
                        .map { pair ->
                            pair.first.forEach { it.setPreserveDecimals(preserveDecimals) }
                            val mainCurrency = pair.first.first { it.isMain }
                            list.forEach { item ->
                                item.currency =
                                    pair.first.firstOrNull { it.id == item.account?.currencyId }
                                        ?: mainCurrency
                                item.rate =
                                    pair.second.firstOrNull { rate -> rate.parentCurrencyId == item.currency?.id }?.rate
                                        ?: 1.0
                            }
                            list
                        }
                }
                .onEach {
                    mDatabase.query("SELECT ScheduleID, EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=ScheduleID) FROM ScheduledTransaction WHERE Type<>0", null).use { cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getInt(0)
                            it.firstOrNull { item -> item.transaction.id == id }?.hasSplits = cursor.getInt(1) > 0
                        }
                    }
                }
                .collect {
                    mAdapter?.setItems(it, requireContext())
                    launchBackgroundTasks(requireContext(), it.isNotEmpty())
                    binding.noScheduledTransactions.visibility =
                        if (it.isNotEmpty()) View.GONE else View.VISIBLE
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_scheduled_transactions, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_schedule_add) {
            val scheduledTransactionIntent = newScheduledIntent(context, 0)
            startActivity(scheduledTransactionIntent)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        if (context == null) {
            return super.onContextItemSelected(item)
        }
        val position: Int = try {
            mAdapter!!.position
        } catch (e: Exception) {
            Log.d(TAG, e.localizedMessage, e)
            return super.onContextItemSelected(item)
        }
        if (position >= mAdapter!!.itemCount) return super.onContextItemSelected(item)
        val transaction =
            (mAdapter!!.getItem(position) as? ScheduleTransactionItem)?.transaction ?: return false
        val currency = mDatabase.currencyDao.getForAccount(transaction.transaction.accountId)
        currency.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
        val sdf = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(
                PreferenceManager.getDefaultSharedPreferences(context)
            ), Locale.getDefault()
        )
        when (item.itemId) {
            R.id.schedule_item_menu_edit -> {
                val scheduledTransactionIntent =
                    newScheduledIntent(context, transaction.transaction.id)
                startActivity(scheduledTransactionIntent)
                return true
            }
            R.id.schedule_item_menu_execute -> {
                if (context != null) {
                    val confirmExecution = PreferenceManager.getDefaultSharedPreferences(context)
                        .getBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, true)
                    if (confirmExecution) {
                        AlertDialog.Builder(requireContext())
                            .setTitle(R.string.schedule_execute_title)
                            .setMessage(
                                String.format(
                                    getString(R.string.schedule_execute_message),
                                    sdf.format(transaction.transaction.nextPayDate),
                                    currency.amountToText(transaction.transaction.amount)
                                )
                            )
                            .setNegativeButton(R.string.dialog_no, null)
                            .setPositiveButton(R.string.schedule_execute) { _: DialogInterface?, _: Int ->
                                executeScheduledTransaction(
                                    requireContext(),
                                    mDatabase,
                                    transaction.transaction
                                )
                            }
                            .show()
                    } else {
                        executeScheduledTransaction(
                            requireContext(),
                            mDatabase,
                            transaction.transaction
                        )
                    }
                }
                return true
            }
            R.id.schedule_item_menu_edit_and_execute -> {
                val transactionIntent =
                    newScheduleExecuteIntent(context, transaction.transaction.id)
                startActivity(transactionIntent)
                return true
            }
            R.id.schedule_item_menu_skip -> if (context != null) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.schedule_skip_title)
                    .setMessage(
                        String.format(
                            getString(R.string.schedule_skip_message),
                            sdf.format(transaction.transaction.nextPayDate),
                            currency.amountToText(transaction.transaction.amount)
                        )
                    )
                    .setNegativeButton(R.string.dialog_no, null)
                    .setPositiveButton(R.string.schedule_skip) { _: DialogInterface?, _: Int ->
                        //Skipping item
                        val scheduledSplits =
                            mDatabase.scheduledTransactionDao.getSplits(transaction.transaction.id)
                        transaction.transaction.skip(mDatabase, transaction.otherTransaction)
                        //Updating history
                        transaction.transaction.updateHistory(
                            mDatabase,
                            transaction.otherTransaction,
                            scheduledSplits,
                            ScheduleEditHistory.Skip
                        )
                        if (transaction.transaction.isNothingToExecute()) {
                            transaction.transaction.updateHistory(
                                mDatabase,
                                transaction.otherTransaction,
                                scheduledSplits,
                                ScheduleEditHistory.NothingToExecute
                            )
                        }
                    }
                    .show()
                return true
            }
            R.id.schedule_item_menu_postpone -> {
                if (activity != null) {
                    val dialog =
                        SchedulePostponeDialogFragment.newInstance(transaction.transaction.nextPayDate)
                    dialog.setListener { date ->
                        if (date.before(transaction.transaction.nextPayDate)) {
                            AlertDialog.Builder(requireContext())
                                .setTitle(R.string.schedule_postpone_wrong_date_title)
                                .setMessage(R.string.schedule_postpone_wrong_date_message)
                                .show()
                        } else {
                            //Postponing item
                            val scheduledSplits =
                                mDatabase.scheduledTransactionDao.getSplits(transaction.transaction.id)
                            postponeScheduledTransaction(
                                transaction.transaction,
                                transaction.otherTransaction,
                                date
                            )
                            //Updating history
                            transaction.transaction.updateHistory(
                                mDatabase,
                                transaction.otherTransaction,
                                scheduledSplits,
                                ScheduleEditHistory.Postpone
                            )
                        }
                    }
                    dialog.show(requireActivity().supportFragmentManager, "SchedulePostponeDialog")
                }
                return true
            }
            R.id.schedule_item_menu_delete -> if (context != null) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.schedule_delete_title)
                    .setMessage(
                        String.format(
                            getString(R.string.schedule_delete_message),
                            sdf.format(transaction.transaction.nextPayDate),
                            currency.amountToText(transaction.transaction.amount)
                        )
                    )
                    .setNegativeButton(R.string.dialog_no, null)
                    .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                        //Removing items
                        val scheduledSplits =
                            mDatabase.scheduledTransactionDao.getSplits(transaction.transaction.id)
                        transaction.transaction.delete(mDatabase, transaction.otherTransaction)
                        //Updating history
                        transaction.transaction.updateHistory(
                            mDatabase,
                            transaction.otherTransaction,
                            scheduledSplits,
                            ScheduleEditHistory.Delete
                        )
                    }
                    .show()
                return true
            }
            R.id.schedule_item_menu_duplicate -> {
                val scheduledTransactionIntent =
                    newScheduledIntent(context, transaction.transaction.id, true)
                startActivity(scheduledTransactionIntent)
                return true
            }
        }
        return super.onContextItemSelected(item)
    }

    private fun executeScheduledTransaction(
        context: Context,
        database: MoneyWalletDatabase,
        transaction: ScheduledTransaction
    ) {
        transaction.execute(context, database, true, eventBus)
    }

    private fun postponeScheduledTransaction(
        model: ScheduledTransaction,
        otherModel: ScheduledTransaction?, nextPayDate: Date
    ) {
        val dao = mDatabase.scheduledTransactionDao
        model.nextPayDate = nextPayDate
        dao.update(model)
        if (otherModel != null) {
            otherModel.nextPayDate = nextPayDate
            dao.update(otherModel)
        }
    }

    private fun launchBackgroundTasks(context: Context, enabled: Boolean) {
        if (enabled) {
            var policy = ExistingPeriodicWorkPolicy.KEEP
            try {
                val info = WorkManager.getInstance(requireContext())
                    .getWorkInfosForUniqueWork(ScheduledTransactionsWorker.JOB_UNIQUE_NAME).get()
                if (info.isEmpty() || info.last().state.isFinished) {
                    policy = ExistingPeriodicWorkPolicy.KEEP
                } else if (info[0].state == WorkInfo.State.ENQUEUED) {
                    return
                }
            } catch (ignored: ExecutionException) {
                policy = ExistingPeriodicWorkPolicy.REPLACE
            } catch (ignored: InterruptedException) {
                policy = ExistingPeriodicWorkPolicy.REPLACE
            }
            val now = Calendar.getInstance(Locale.getDefault())
            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                resetTime()
                this[Calendar.HOUR_OF_DAY] = 12
            }
            if (now.after(calendar)) calendar.add(Calendar.DATE, 1)
            val scheduleRequest = PeriodicWorkRequest.Builder(
                ScheduledTransactionsWorker::class.java,
                1,
                TimeUnit.DAYS
            )
                .setInitialDelay(calendar.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                ScheduledTransactionsWorker.JOB_UNIQUE_NAME,
                policy,
                scheduleRequest
            )
        } else {
            WorkManager.getInstance(context)
                .cancelUniqueWork(ScheduledTransactionsWorker.JOB_UNIQUE_NAME)
        }
    }

    inner class ScheduleEditActivityContract : ActivityResultContract<Int?, String?>() {
        override fun createIntent(context: Context, input: Int?): Intent {
            return newScheduledIntent(getContext(), input!!)
        }

        override fun parseResult(resultCode: Int, intent: Intent?): String? {
            return null
        }
    }

    companion object {
        private val TAG = ScheduledTransactionListFragment::class.java.name
        fun newInstance(): ScheduledTransactionListFragment {
            val fragment = ScheduledTransactionListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
