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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.budgets.BudgetActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetDetailsBinding
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.viewModels.AmountLeft
import ru.alexeystarchikov.moneywallet.viewModels.AmountSpend
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel
import java.math.BigDecimal
import java.text.SimpleDateFormat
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
                    .filterNotNull()
                    .collect { budget ->
                        viewModel.setBudget(budget)
                        val actionBar = (activity as? SingleFragmentActivity)?.supportActionBar
                        actionBar?.title = String.format(
                            Locale.getDefault(),
                            getString(R.string.budget_details_title),
                            budget.name.replace("\"", "\\\"")
                        )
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
                viewModel.budget.collect { updateBudgetPeriodTitle(it) }
            }
        }
        val mainCurrency = viewModel.mainCurrency.onEach {
            it.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(mainCurrency, viewModel.limit) { currency, limit ->
                    currency.amountToText(limit)
                }.collect { binding.budgetDetailsLimit.text = it }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.amountSpendStatus.collect {
                    binding.budgetDetailsSpendHeader.text = when (it) {
                        AmountSpend.Spend -> getString(R.string.budget_details_spend)
                        AmountSpend.Earned -> getString(R.string.budget_details_earned)
                        else -> ""
                    }
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(mainCurrency, viewModel.amountSpend) { currency, limit ->
                    currency.amountToText(limit)
                }.collect { binding.budgetDetailsSpend.text = it }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.amountLeftStatus.collect {
                    binding.budgetDetailsLeftHeader.text = when (it) {
                        AmountLeft.SpendOverdraft -> getString(R.string.budget_details_spend_overdraft)
                        AmountLeft.Left -> getString(R.string.budget_details_left)
                        AmountLeft.OverEarned -> getString(R.string.budget_details_over_earned)
                        AmountLeft.NotEarned -> getString(R.string.budget_details_not_earned)
                        else -> ""
                    }
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(mainCurrency, viewModel.amountLeft) { currency, limit ->
                    currency.amountToText(limit)
                }.collect { binding.budgetDetailsLeft.text = it }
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
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val adapterFlow = mainCurrency.onEach {
                    val statisticsAdapter = BudgetStatisticsAdapter(it)
                    binding.budgetDetailsStatistics.adapter = statisticsAdapter
                }
                combine(adapterFlow, viewModel.statistics()) { _, list -> list }
                    .collect {
                        (binding.budgetDetailsStatistics.adapter as BudgetStatisticsAdapter).setItems(
                            it
                        )
                    }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.leftWithPeriodsHeader.collect {
                    binding.leftWithPeriodsTitle.text = when (it) {
                        AmountLeft.SpendOverdraft -> getString(R.string.budget_details_spend_overdraft)
                        AmountLeft.Left -> getString(R.string.budget_details_left)
                        AmountLeft.OverEarned -> getString(R.string.budget_details_over_earned)
                        AmountLeft.NotEarned -> getString(R.string.budget_details_not_earned)
                        else -> ""
                    }

                    binding.leftWithPeriodsTitle.visibility =
                        if (it == AmountLeft.Unknown) View.GONE else View.VISIBLE
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(mainCurrency, viewModel.leftWithPeriodsValue) { currency, value ->
                    if (value != null) {
                        binding.leftWithPeriodsValue.visibility = View.VISIBLE
                        binding.leftWithPeriodsValue.text =
                            (if (value >= BigDecimal.ZERO) "+" else "-") + currency.amountToText(
                                value.abs()
                            )
                        binding.leftWithPeriodsValue.setTextColor(
                            ContextCompat.getColor(
                                requireContext(),
                                if (value >= BigDecimal.ZERO) R.color.amountPositive else R.color.amountNegative
                            )
                        )
                    } else {
                        binding.leftWithPeriodsValue.visibility = View.GONE
                    }
                }.collect {}
            }
        }
    }

    private fun updateBudgetPeriodTitle(budget: Budget) {
        val budgetTypeHelper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
        if (budget.type === BudgetType.Weekly) {
            val sdf = SimpleDateFormat("EEEE", Locale.getDefault())
            binding.budgetDetailsPeriod.text =
                String.format(
                    Locale.getDefault(),
                    getString(R.string.budget_details_period),
                    sdf.format(budgetTypeHelper.dateStart),
                    sdf.format(budgetTypeHelper.budgetDateEnd)
                )
        } else if (budget.type === BudgetType.Monthly) {
            if (budget.startDate == null && budget.endDate == null) {
                val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                binding.budgetDetailsPeriod.text = sdf.format(budgetTypeHelper.dateStart)
            } else {
                val sdf = SimpleDateFormat("dd MMMM", Locale.getDefault())
                binding.budgetDetailsPeriod.text =
                    String.format(
                        Locale.getDefault(),
                        getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.dateStart),
                        sdf.format(budgetTypeHelper.budgetDateEnd)
                    )
            }
        } else if (budget.type === BudgetType.Yearly) {
            if (budget.startDate == null && budget.endDate == null) {
                val sdf = SimpleDateFormat("yyyy", Locale.getDefault())
                binding.budgetDetailsPeriod.text = sdf.format(budgetTypeHelper.dateStart)
            } else {
                val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                binding.budgetDetailsPeriod.text =
                    String.format(
                        Locale.getDefault(),
                        getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.dateStart),
                        sdf.format(budgetTypeHelper.budgetDateEnd)
                    )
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
