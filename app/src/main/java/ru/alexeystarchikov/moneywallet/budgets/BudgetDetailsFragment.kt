package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.budgets.BudgetActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel.PeriodInfo
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetDetailsBinding
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Budget
import java.util.*
import javax.inject.Inject

class BudgetDetailsFragment : Fragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    lateinit var viewModel: BudgetDetailsViewModel
    private var adapter: TransactionAdapter? = null
    private var _binding: FragmentBudgetDetailsBinding? = null
    private val binding get() = _binding!!
    private lateinit var job: Job

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        ).get(BudgetDetailsViewModel::class.java)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        setHasOptionsMenu(true)
        // Inflate the layout for this fragment
        _binding = FragmentBudgetDetailsBinding.inflate(inflater, container, false)
        if (arguments != null) {
            lifecycleScope.launch {
                database.budgetDao.getLive(requireArguments().getUUID(ARG_BUDGET_ID))
                    .collect { budget: Budget? ->
                        if (budget != null) {
                            viewModel.setBudget(budget)
                            if (activity != null) {
                                val actionBar =
                                    (activity as SingleFragmentActivity?)!!.supportActionBar
                                actionBar?.title = String.format(
                                    Locale.getDefault(),
                                    getString(R.string.budget_details_title),
                                    budget.name.replace("\"", "\\\"")
                                )
                            }
                        }
                    }
            }
            binding.budgetDetailsEdit.setOnClickListener {
                val budgetIntent = newIntent(context, requireArguments().getUUID(ARG_BUDGET_ID))
                startActivity(budgetIntent)
            }
        }
        binding.budgetDetailsTransactions.layoutManager = LinearLayoutManager(context)
        binding.budgetDetailsStatistics.layoutManager = LinearLayoutManager(context)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.period().observe(
            viewLifecycleOwner,
            { text: String -> binding.budgetDetailsPeriod.text = text })
        viewModel.limit()
            .observe(viewLifecycleOwner, { text: String -> binding.budgetDetailsLimit.text = text })
        viewModel.spendHeader().observe(
            viewLifecycleOwner,
            { text: String -> binding.budgetDetailsSpendHeader.text = text })
        viewModel.spend()
            .observe(viewLifecycleOwner, { text: String -> binding.budgetDetailsSpend.text = text })
        viewModel.leftHeader().observe(
            viewLifecycleOwner,
            { text: String -> binding.budgetDetailsLeftHeader.text = text })
        viewModel.left()
            .observe(viewLifecycleOwner, { text: String -> binding.budgetDetailsLeft.text = text })
        viewModel.progress().observe(viewLifecycleOwner, { x: Double ->
            binding.budgetDetailsProgress.progress = x.toInt()
            binding.budgetDetailsPercent.text = String.format(Locale.getDefault(), "%.2f%%", x)
        })
        viewModel.transactions()
            .observe(viewLifecycleOwner, { factory ->
                if (::job.isInitialized)
                    job.cancel()
                job = Job()
                if (adapter == null) {
                    adapter = TransactionAdapter(
                        requireContext(),
                        database,
                        factory,
                        null,
                        null
                    )
                    binding.budgetDetailsTransactions.adapter = adapter
                } else {
                    adapter?.setDataSourceFactory(factory)
                }
                viewLifecycleOwner.lifecycleScope.launch(job) {
                    adapter!!.transactionsPager.flow.collectLatest { pagingData ->
                        adapter?.submitData(
                            pagingData
                        )
                    }
                }
            })
        val statisticsAdapter = BudgetStatisticsAdapter()
        binding.budgetDetailsStatistics.adapter = statisticsAdapter
        viewModel.statistics().observe(
            viewLifecycleOwner,
            { value: List<PeriodInfo> -> statisticsAdapter.setItems(value) })
        viewModel.leftWithPeriodsHeader().observe(viewLifecycleOwner, { text: String? ->
            binding.leftWithPeriodsTitle.visibility =
                if (text.isNullOrBlank()) View.GONE else View.VISIBLE
            binding.leftWithPeriodsTitle.text = text
        })
        viewModel.leftWithPeriodsValue().observe(viewLifecycleOwner, { text: String? ->
            binding.leftWithPeriodsValue.visibility =
                if (text.isNullOrBlank()) View.GONE else View.VISIBLE
            if (context != null && !text.isNullOrBlank()) {
                binding.leftWithPeriodsValue.text = text
                binding.leftWithPeriodsValue.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        if (text.startsWith("+")) R.color.amountPositive else R.color.amountNegative
                    )
                )
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_BUDGET_ID = "BUDGET_ID"

        fun newInstance(budgetId: UUID): BudgetDetailsFragment =
            BudgetDetailsFragment().apply {
                arguments = Bundle().apply {
                    putUUID(ARG_BUDGET_ID, budgetId)
                }
            }
    }
}
