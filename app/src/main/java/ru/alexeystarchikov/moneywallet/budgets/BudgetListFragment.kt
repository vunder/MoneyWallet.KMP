package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import android.view.*
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.leinardi.android.speeddial.SpeedDialActionItem
import io.reactivex.rxjava3.disposables.Disposable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetListBinding
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class BudgetListFragment : FragmentBase() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    private var mAdapter: BudgetAdapter? = null

    private var _binding: FragmentBudgetListBinding? = null
    private val binding get() = _binding!!
    private lateinit var mSyncNotificationSubscription: Disposable
    private val mNotificationsFlow = MutableSharedFlow<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentBudgetListBinding.inflate(inflater, container, false)

        binding.budgetRecyclerView.layoutManager = LinearLayoutManager(context)
        lifecycleScope.launch {
            mDatabase.currencyDao.mainCurrency()
                .collect { mainCurrency ->
                    mainCurrency.setPreserveDecimals(
                        PreferencesHelper.getPreserveDecimals(
                            requireContext()
                        )
                    )
                    mAdapter = BudgetAdapter(
                        mainCurrency,
                        PreferencesHelper.getTransactionDateFormat(requireContext())
                    ) { budget ->
                        requireActivity().supportFragmentManager.let {
                            BudgetMenuBottomSheetFragment.newInstance(budget).apply {
                                onEdit = ::edit
                                onDelete = ::delete
                                show(it, tag)
                            }
                        }
                    }
                    binding.budgetRecyclerView.adapter = mAdapter
                }
        }
        binding.buttonAdd.inflate(R.menu.menu_budgets_add_action)
        binding.buttonAdd.setOnActionSelectedListener { actionItem: SpeedDialActionItem ->
            lifecycleScope.launch(Dispatchers.IO) {
                val hasItems = mDatabase.accountDao.hasItems()
                if (!hasItems && actionItem.id != R.id.add_budget && context != null) {
                    withContext(Dispatchers.Main) {
                        AlertDialog.Builder(requireContext())
                            .setTitle(R.string.transaction_create_title)
                            .setMessage(R.string.transaction_cannot_create_without_accounts)
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                    }
                    return@launch
                }

                when (actionItem.id) {
                    R.id.add_budget -> {
                        val budgetIntent = BudgetActivity.newIntent(context, emptyGuid())
                        startActivity(budgetIntent)
                    }
                    R.id.add_transaction -> {
                        val transactionIntent = TransactionActivity.newIntent(requireContext())
                        startActivity(transactionIntent)
                    }
                    R.id.add_scheduled_transaction -> {
                        val scheduledTransactionIntent =
                            TransactionActivity.newScheduledIntent(requireContext(), emptyGuid())
                        startActivity(scheduledTransactionIntent)
                    }
                    R.id.scan_qrcode -> startScanQrCode(requireActivity())
                }
            }
            false
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mSyncNotificationSubscription = eventBus.queue(EventQueue.SYNC_NOTIFICATION_EVENT)
            .filter { it.tableName == "Budget" }
            .doOnNext {
                lifecycleScope.launch {
                    mNotificationsFlow.emit(it.tableName)
                }
            }
            .subscribe()

        lifecycleScope.launchWhenResumed {
            merge(
                flowOf("Budget"),
                mNotificationsFlow
            )
                .flatMapLatest { mDatabase.budgetDao.allObservable }
                .collect { budgets ->
                    for (budget in budgets) {
                        val budgetTypeHelper = BudgetTypeHelper(
                            budget.type,
                            budget.startDate,
                            budget.endDate
                        )
                        if (budget.lastUpdate != null && budget.lastUpdate!! < budgetTypeHelper.dateStart) {
                            withContext(Dispatchers.IO) {
                                val balance =
                                    BudgetBalanceHelper.getBudgetBalance(budget, mDatabase)
                                budget.balance = balance
                                budget.lastUpdate = Calendar.getInstance(Locale.getDefault()).time
                                mDatabase.budgetDao.update(budget)
                            }
                            return@collect
                        }
                    }
                    mAdapter?.setData(budgets)
                    binding.noBudgets.visibility =
                        if (budgets.isNotEmpty()) View.GONE else View.VISIBLE
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        mSyncNotificationSubscription.dispose()
    }

    private fun edit(budget: Budget) {
        val budgetIntent = BudgetActivity.newIntent(context, budget.id)
        startActivity(budgetIntent)
    }

    private fun delete(budget: Budget) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.budget_delete_title)
            .setMessage(getString(R.string.budget_delete_message, budget.name))
            .setCancelable(true)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.budget_delete_button_yes) { _, _ ->
                mDatabase.budgetDao.remove(budget)
                eventBus.publish(
                    EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                    DataChangeNotification("Budget", budget)
                )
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
