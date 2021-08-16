package ru.alexeystarchikov.moneywallet.budgets

import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.*
import android.view.ContextMenu.ContextMenuInfo
import android.view.View.OnCreateContextMenuListener
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.ActivityResult
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.leinardi.android.speeddial.SpeedDialActionItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.TransactionActivity.Companion.newScheduledIntent
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetListBinding
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.ScanQRCodeLifecycleObserver
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper.processScanResult
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import kotlin.math.min

class BudgetListFragment : Fragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mAdapter: BudgetAdapter? = null
    private var observer: ScanQRCodeLifecycleObserver? = null

    private var _binding: FragmentBudgetListBinding? = null
    private val binding get() = _binding!!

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
        setHasOptionsMenu(true)
        // Inflate the layout for this fragment
        _binding = FragmentBudgetListBinding.inflate(inflater, container, false)

        binding.budgetRecyclerView.layoutManager = LinearLayoutManager(context)
        lifecycleScope.launchWhenStarted {
            mDatabase.currencyDao.mainCurrency()
                .collect { mainCurrency ->
                    mainCurrency.setPreserveDecimals(
                        PreferencesHelper.getPreserveDecimals(
                            requireContext()
                        )
                    )
                    mAdapter = BudgetAdapter(
                        requireContext(),
                        mainCurrency,
                        PreferencesHelper.getTransactionDateFormat(requireContext()),
                        null
                    )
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
                        val budgetIntent = BudgetActivity.newIntent(context, 0)
                        startActivity(budgetIntent)
                    }
                    R.id.add_transaction -> {
                        val transactionIntent = newIntent(context)
                        startActivity(transactionIntent)
                    }
                    R.id.add_scheduled_transaction -> {
                        val scheduledTransactionIntent = newScheduledIntent(context, 0)
                        startActivity(scheduledTransactionIntent)
                    }
                    R.id.scan_qrcode -> observer!!.scan()
                }
            }
            false
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launchWhenStarted {
            mDatabase.budgetDao.allObservable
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
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_budgets, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_budgets_add) {
            val budgetIntent = BudgetActivity.newIntent(context, 0)
            startActivity(budgetIntent)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        if (mAdapter == null)
            return super.onContextItemSelected(item)

        val position = try {
            mAdapter!!.position
        } catch (e: Exception) {
            Log.d(TAG, e.localizedMessage, e)
            return super.onContextItemSelected(item)
        }
        if (position < 0 || position >= mAdapter!!.mBudgets!!.size) return super.onContextItemSelected(
            item
        )
        val budget = mAdapter!!.mBudgets!![position]
        when (item.itemId) {
            R.id.budget_item_menu_edit -> {
                val budgetIntent = BudgetActivity.newIntent(context, budget.id)
                startActivity(budgetIntent)
                return true
            }
            R.id.budget_item_menu_delete -> {
                if (context != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.budget_delete_title)
                        .setMessage(getString(R.string.budget_delete_message, budget.name))
                        .setCancelable(true)
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setPositiveButton(R.string.budget_delete_button_yes) { _: DialogInterface?, _: Int ->
                            mDatabase.budgetDao.remove(budget)
                            mAdapter!!.notifyItemRemoved(position)
                        }
                        .show()
                }
                return true
            }
        }
        return super.onContextItemSelected(item)
    }

    private inner class BudgetHolder(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        private val dayMonthFormat: String
    ) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_budget, parent, false)),
        View.OnClickListener, OnCreateContextMenuListener {
        private val mNameTextView: TextView
        private val mPeriodTextView: TextView
        private val mLimitTextView: TextView
        private val mBalanceTextView: TextView
        private val mPercentTextView: TextView
        private val mProgressBar: ProgressBar
        private var mBudget: Budget? = null

        fun bind(budget: Budget, currency: Currency?) {
            mBudget = budget
            mNameTextView.text = mBudget!!.name
            mLimitTextView.text = currency!!.amountToText(mBudget!!.limit)
            mBalanceTextView.text = currency.amountToText(mBudget!!.balance)
            var progress = 0.0
            if (mBudget!!.balance != null && mBudget!!.limit.compareTo(BigDecimal.ZERO) != 0) {
                progress = mBudget!!.balance!!
                    .divide(mBudget!!.limit, MathContext.DECIMAL128)
                    .multiply(BigDecimal.valueOf(100))
                    .abs()
                    .toDouble()
            }
            mProgressBar.progress = min(progress, 100.0).toInt()
            mPercentTextView.text = String.format(Locale.getDefault(), "%.2f%%", progress)
            val helper = BudgetTypeHelper(mBudget!!.type, mBudget!!.startDate, mBudget!!.endDate)
            val dateFormat = when (mBudget!!.type) {
                BudgetType.Weekly -> {
                    SimpleDateFormat("E", Locale.getDefault())
                }
                BudgetType.Monthly -> {
                    SimpleDateFormat(dayMonthFormat, Locale.getDefault())
                }
                BudgetType.Yearly -> {
                    SimpleDateFormat("MMM", Locale.getDefault())
                }
            }
            val text =
                "${dateFormat.format(helper.dateStart)} - ${dateFormat.format(helper.budgetDateEnd)}"
            mPeriodTextView.text = text
        }

        override fun onClick(view: View) {
            val intent = BudgetDetailsActivity.newIntent(context, mBudget!!.id)
            startActivity(intent)
        }

        override fun onCreateContextMenu(
            contextMenu: ContextMenu?,
            view: View?,
            contextMenuInfo: ContextMenuInfo?
        ) {
            if (activity != null) {
                val inflater = activity!!.menuInflater
                inflater.inflate(R.menu.context_menu_budget_item, contextMenu)
            }
        }

        init {
            itemView.setOnClickListener(this)
            mNameTextView = itemView.findViewById(R.id.budget_name)
            mPeriodTextView = itemView.findViewById(R.id.budget_period)
            mLimitTextView = itemView.findViewById(R.id.budget_limit)
            mBalanceTextView = itemView.findViewById(R.id.budget_balance)
            mProgressBar = itemView.findViewById(R.id.budget_progress)
            mPercentTextView = itemView.findViewById(R.id.budget_percent)
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    private inner class BudgetAdapter(
        context: Context,
        private val mCurrency: Currency,
        private val dateFormat: String,
        var mBudgets: List<Budget>?
    ) : RecyclerView.Adapter<BudgetHolder>() {
        var position = 0

        override fun getItemCount(): Int {
            return if (mBudgets != null) mBudgets!!.size else 0
        }

        override fun onBindViewHolder(holder: BudgetHolder, position: Int) {
            val budget = mBudgets!![position]
            holder.bind(budget, mCurrency)
            holder.itemView.setOnLongClickListener {
                this.position = holder.bindingAdapterPosition
                false
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BudgetHolder {
            val layoutInflater = LayoutInflater.from(context)
            return BudgetHolder(layoutInflater, parent, dateFormat)
        }

        fun setData(budgets: List<Budget>?) {
            mBudgets = budgets
            notifyDataSetChanged()
        }
    }

    companion object {
        private val TAG = BudgetListFragment::class.java.name
        fun newInstance(): BudgetListFragment {
            val fragment = BudgetListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
