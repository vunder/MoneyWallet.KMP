package ru.alexeystarchikov.moneywallet.Budgets

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.paging.DataSource
import androidx.paging.PagedList
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.Unbinder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import ru.alexeystarchikov.moneywallet.Budgets.BudgetActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RecyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel.PeriodInfo
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.util.*
import javax.inject.Inject

class BudgetDetailsFragment : Fragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @BindView(R.id.budget_details_period)
    lateinit var mPeriodTextView: TextView

    @BindView(R.id.budget_details_limit)
    lateinit var mLimitTextView: TextView

    @BindView(R.id.budget_details_spend_header)
    lateinit var mSpendHeaderTextView: TextView

    @BindView(R.id.budget_details_spend)
    lateinit var mSpendTextView: TextView

    @BindView(R.id.budget_details_left_header)
    lateinit var mLeftHeaderTextView: TextView

    @BindView(R.id.budget_details_left)
    lateinit var mLeftTextView: TextView

    @BindView(R.id.budget_details_percent)
    lateinit var mPercentTextView: TextView

    @BindView(R.id.budget_details_progress)
    lateinit var mProgressProgressBar: ProgressBar

    @BindView(R.id.budget_details_statistics)
    lateinit var statisticsRecyclerView: RecyclerView

    @BindView(R.id.left_with_periods_title)
    lateinit var leftWithPeriodsTitleTextView: TextView

    @BindView(R.id.left_with_periods_value)
    lateinit var leftWithPeriodsValueTextView: TextView

    @BindView(R.id.budget_details_transactions)
    lateinit var mTransactionsRV: RecyclerView

    @BindView(R.id.budget_details_edit)
    lateinit var mEditButton: FloatingActionButton

    lateinit var viewModel: BudgetDetailsViewModel
    private var unbinder: Unbinder? = null
    private var adapter: TransactionAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(BudgetDetailsViewModel::class.java)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        setHasOptionsMenu(true)
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_budget_details, container, false)
        unbinder = ButterKnife.bind(this, view)
        if (arguments != null) {
            database.budgetDao.getLive(requireArguments().getInt(ARG_BUDGET_ID)).observe(viewLifecycleOwner, { budget: Budget? ->
                if (budget != null) {
                    viewModel.setBudget(budget)
                    if (activity != null) {
                        val actionBar = (activity as SingleFragmentActivity?)!!.supportActionBar
                        actionBar?.title = String.format(
                                Locale.getDefault(),
                                getString(R.string.budget_details_title),
                                budget.name.replace("\"", "\\\"")
                        )
                    }
                }
            })
            RxView.clickEvents(mEditButton)
                    .doOnNext {
                        val budgetIntent = newIntent(context, requireArguments().getInt(ARG_BUDGET_ID))
                        startActivity(budgetIntent)
                    }
                    .subscribe()
        }
        mTransactionsRV.layoutManager = LinearLayoutManager(context)
        statisticsRecyclerView.layoutManager = LinearLayoutManager(context)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.period().observe(viewLifecycleOwner, { text: String? -> mPeriodTextView.text = text })
        viewModel.limit().observe(viewLifecycleOwner, { text: String? -> mLimitTextView.text = text })
        viewModel.spendHeader().observe(viewLifecycleOwner, { text: String? -> mSpendHeaderTextView.text = text })
        viewModel.spend().observe(viewLifecycleOwner, { text: String? -> mSpendTextView.text = text })
        viewModel.leftHeader().observe(viewLifecycleOwner, { text: String? -> mLeftHeaderTextView.text = text })
        viewModel.left().observe(viewLifecycleOwner, { text: String? -> mLeftTextView.text = text })
        viewModel.progress().observe(viewLifecycleOwner, { x: Double ->
            mProgressProgressBar.progress = x.toInt()
            mPercentTextView.text = String.format(Locale.getDefault(), "%.2f%%", x)
        })
        viewModel.transactions().observe(viewLifecycleOwner, { factory: DataSource.Factory<Int?, Transaction?>? ->
            adapter?.mTransactionsList?.removeObservers(viewLifecycleOwner)
            adapter = TransactionAdapter(
                    activity,
                    database,
                    factory,
                    null,
                    null
            )
            adapter!!.mTransactionsList.observe(viewLifecycleOwner, { pagedList: PagedList<Transaction> -> adapter!!.submitList(pagedList) })
            mTransactionsRV.adapter = adapter
        })
        val statisticsAdapter = BudgetStatisticsAdapter()
        statisticsRecyclerView.adapter = statisticsAdapter
        viewModel.statistics().observe(viewLifecycleOwner, { value: List<PeriodInfo> -> statisticsAdapter.setItems(value) })
        viewModel.leftWithPeriodsHeader().observe(viewLifecycleOwner, { text: String? ->
            leftWithPeriodsTitleTextView.visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
            leftWithPeriodsTitleTextView.text = text
        })
        viewModel.leftWithPeriodsValue().observe(viewLifecycleOwner, { text: String? ->
            leftWithPeriodsValueTextView.visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
            if (context != null && !text.isNullOrBlank()) {
                leftWithPeriodsValueTextView.text = text
                leftWithPeriodsValueTextView.setTextColor(ContextCompat.getColor(
                        requireContext(),
                        if (text.startsWith("+")) R.color.amountPositive else R.color.amountNegative)
                )
            }
        })
    }

    override fun onDestroyView() {
        unbinder!!.unbind()
        super.onDestroyView()
    }

    companion object {
        private const val ARG_BUDGET_ID = "BUDGET_ID"
        fun newInstance(budgetId: Int): BudgetDetailsFragment {
            val args = Bundle()
            args.putInt(ARG_BUDGET_ID, budgetId)
            val fragment = BudgetDetailsFragment()
            fragment.arguments = args
            return fragment
        }
    }
}