package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.budgets.BudgetActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetDetailsBinding
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel.PeriodInfo
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetDetailsFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private val viewModel: BudgetDetailsViewModel by activityViewModels()
    private var adapter: TransactionAdapter? = null
    private var _binding: FragmentBudgetDetailsBinding? = null
    private val binding get() = _binding!!
    private lateinit var job: Job

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentBudgetDetailsBinding.inflate(inflater, container, false)
        if (arguments != null) {
            lifecycleScope.launch {
                database.budgetDao.getLive(requireArguments().getUUID(ARG_BUDGET_ID))
                    .collect { budget: Budget? ->
                        if (budget != null) {
                            viewModel.setBudget(budget)
                            val actionBar = (activity as? SingleFragmentActivity)?.supportActionBar
                            actionBar?.title = String.format(
                                Locale.getDefault(),
                                getString(R.string.budget_details_title),
                                budget.name.replace("\"", "\\\"")
                            )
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

        val actionBar = (activity as SingleFragmentActivity).supportActionBar!!
        val window = requireActivity().window
        val decor = window.decorView

        val views = ArrayList<View>()
        decor.findViewsWithText(views, actionBar.title, View.FIND_VIEWS_WITH_TEXT)

        ViewCompat.setTransitionName(views[0], "name")
        ViewCompat.setTransitionName(binding.budgetDetailsPeriod, "period")
        ViewCompat.setTransitionName(binding.budgetDetailsLimit, "limit")
        ViewCompat.setTransitionName(binding.budgetDetailsSpend, "balance")
        ViewCompat.setTransitionName(binding.budgetDetailsPercent, "percent")
//        ViewCompat.setTransitionName(binding.budgetDetailsProgress, "progress")

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.period().collect { text: String ->
                    binding.budgetDetailsPeriod.text = text
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.limit().collect { text: String ->
                    binding.budgetDetailsLimit.text = text
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.spendHeader()
                    .collect { text: String -> binding.budgetDetailsSpendHeader.text = text }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.spend().collect { text: String ->
                    binding.budgetDetailsSpend.text = text
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.leftHeader()
                    .collect { text: String -> binding.budgetDetailsLeftHeader.text = text }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.left().collect { text: String ->
                    binding.budgetDetailsLeft.text = text
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.progress().collect { x: Double ->
                    binding.budgetDetailsProgress.progress = x.toInt()
                    binding.budgetDetailsPercent.text =
                        String.format(Locale.getDefault(), "%.2f%%", x)
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.transactions().collect { factory ->
                    if (::job.isInitialized)
                        job.cancel()
                    job = Job()
                    if (adapter == null) {
                        adapter = TransactionAdapter(
                            requireContext(),
                            database,
                            factory,
                            ::editTransactionClick,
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
                }
            }
        }
        val statisticsAdapter = BudgetStatisticsAdapter()
        binding.budgetDetailsStatistics.adapter = statisticsAdapter
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.statistics()
                    .collect { value: List<PeriodInfo> -> statisticsAdapter.setItems(value) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.leftWithPeriodsHeader().collect { text: String? ->
                    binding.leftWithPeriodsTitle.visibility =
                        if (text.isNullOrBlank()) View.GONE else View.VISIBLE
                    binding.leftWithPeriodsTitle.text = text
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.leftWithPeriodsValue().collect { text: String? ->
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
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun editTransactionClick(id: UUID) =
        startActivity(TransactionActivity.newIntent(requireContext(), id))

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
