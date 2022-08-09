package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.*
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.FragmentScheduledTransactionsBinding
import ru.alexeystarchikov.moneywallet.dialogs.SchedulePostponeDialogFragment
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.ScanQRCodeLifecycleObserver
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.processScanResult
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions.ScheduledTransactionAdapter
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class ScheduledTransactionListFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    private var _binding: FragmentScheduledTransactionsBinding? = null
    private val binding get() = _binding!!
    private var mAdapter: ScheduledTransactionAdapter? = null
    private var observer: ScanQRCodeLifecycleObserver? = null
    private val contract =
        registerForActivityResult<UUID, String>(ScheduleEditActivityContract()) { }
    private lateinit var sdf: SimpleDateFormat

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
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_create_title)
                    .setMessage(R.string.transaction_cannot_create_without_accounts)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
                return@setOnActionSelectedListener false
            }
            when (actionItem.id) {
                R.id.add_scheduled_transaction -> {
                    val scheduledTransactionIntent =
                        TransactionActivity.newScheduledIntent(requireContext(), emptyGuid())
                    startActivity(scheduledTransactionIntent)
                }
                R.id.add_transaction -> {
                    val transactionIntent = TransactionActivity.newIntent(requireContext())
                    startActivity(transactionIntent)
                }
                R.id.scan_qrcode -> observer!!.scan()
            }
            false
        }

        lifecycleScope.launch {
            mDatabase.currencyDao.mainCurrency()
                .collect { mainCurrency ->
                    val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
                    mainCurrency.setPreserveDecimals(preserveDecimals)
                    mAdapter = ScheduledTransactionAdapter(
                        mainCurrency,
                        PreferencesHelper.getTransactionDateFormat(requireContext()),
                        { id -> contract.launch(id) },
                        { details ->
                            requireActivity().supportFragmentManager.let {
                                ScheduledTransactionMenuBottomSheetFragment.newInstance(details)
                                    .apply {
                                        onEdit = ::edit
                                        onExecute = ::execute
                                        onEditAndExecute = ::editAndExecute
                                        onSkip = ::skip
                                        onPostpone = ::postpone
                                        onDelete = ::delete
                                        onDuplicate = ::duplicate
                                        show(it, tag)
                                    }
                            }
                        }
                    )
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

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

        lifecycleScope.launch {
            val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
            combine(
                mDatabase.scheduledTransactionDao.liveScheduleDetails,
                mDatabase.scheduledTransactionDao.liveScheduleTransferDetails,
                mDatabase.currencyDao.observeAll(),
                mDatabase.currencyRateDao.latestRates()
            ) { details, otherDetails, currencies, rates ->
                details.filter { it.otherTransaction != null }
                    .forEach { item ->
                        otherDetails.firstOrNull { o -> o.transaction.otherTransactionId == item.transaction.id }
                            ?.let { otherItem ->
                                item.otherAccount = otherItem.account
                                item.otherReceiver = otherItem.receiver
                                item.otherCategory = otherItem.category
                                item.otherProject = otherItem.project
                            }
                    }
                currencies.forEach { it.setPreserveDecimals(preserveDecimals) }
                val mainCurrency = currencies.first { it.isMain }
                details.forEach { item ->
                    item.currency =
                        currencies.firstOrNull { it.id == item.account?.currencyId }
                            ?: mainCurrency
                    item.rate =
                        rates.firstOrNull { rate -> rate.parentCurrencyId == item.currency?.id }?.rate
                            ?: 1.0
                }

                details
            }.onEach {
                mDatabase.query(
                    "SELECT ScheduleID, EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=ScheduleID) FROM ScheduledTransaction WHERE Type<>0",
                    null
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getUUID(0)
                        it.firstOrNull { item -> item.transaction.id == id }?.hasSplits =
                            cursor.getInt(1) > 0
                    }
                }
            }.collect {
                mAdapter?.setItems(it, requireContext())
                launchBackgroundTasks(requireContext(), it.isNotEmpty())
                binding.noScheduledTransactions.visibility =
                    if (it.isNotEmpty()) View.GONE else View.VISIBLE
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sdf = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(requireContext()),
            Locale.getDefault()
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_scheduled_transactions, menu)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.menu_schedule_add) {
            val scheduledTransactionIntent = TransactionActivity.newScheduledIntent(requireContext(), emptyGuid())
            startActivity(scheduledTransactionIntent)
            return true
        }
        return false
    }

    private fun edit(transaction: ScheduledTransactionDetails) {
        val scheduledTransactionIntent =
            TransactionActivity.newScheduledIntent(requireContext(), transaction.transaction.id)
        startActivity(scheduledTransactionIntent)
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

    private fun editAndExecute(transaction: ScheduledTransactionDetails) {
        val transactionIntent =
            TransactionActivity.newScheduleExecuteIntent(requireContext(), transaction.transaction.id)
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
                eventBus.publish(
                    EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                    DataChangeNotification("ScheduledTransaction", transaction.transaction)
                )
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

    private fun delete(transaction: ScheduledTransactionDetails) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.schedule_delete_title)
            .setMessage(
                String.format(
                    getString(R.string.schedule_delete_message),
                    sdf.format(transaction.transaction.nextPayDate),
                    transaction.currency?.amountToText(transaction.transaction.amount)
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
    }

    private fun duplicate(transaction: ScheduledTransactionDetails) {
        val scheduledTransactionIntent =
            TransactionActivity.newScheduledIntent(requireContext(), transaction.transaction.id, true)
        startActivity(scheduledTransactionIntent)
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

    inner class ScheduleEditActivityContract : ActivityResultContract<UUID, String?>() {
        override fun createIntent(context: Context, input: UUID): Intent {
            return TransactionActivity.newScheduledIntent(context, input)
        }

        override fun parseResult(resultCode: Int, intent: Intent?): String? {
            return null
        }
    }

    companion object {
        fun newInstance(): ScheduledTransactionListFragment {
            val fragment = ScheduledTransactionListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
