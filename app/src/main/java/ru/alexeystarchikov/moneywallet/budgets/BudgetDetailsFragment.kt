package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.budgets.BudgetActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountSpend
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetDetailsBinding
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.recyclerView.TransactionAdapter
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class BudgetDetailsFragment : ComposableFragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private val viewModel: BudgetDetailsViewModel by activityViewModels()
    private var adapter: TransactionAdapter? = null
    private var _binding: FragmentBudgetDetailsBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.setBudgetId(requireArguments().getUUID(ARG_BUDGET_ID))
    }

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
        adapter = TransactionAdapter(
            requireContext(),
            database,
            ::editTransactionClick,
            null
        )
        binding.budgetDetailsTransactions.adapter = adapter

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

        val mainCurrency = viewModel.mainCurrency.onEach {
            it.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    viewModel.budget.collect { updateBudgetPeriodTitle(it) }
                }
                launch {
                    combine(mainCurrency, viewModel.limit) { currency, limit ->
                        currency.amountToText(limit)
                    }.collect { binding.budgetDetailsLimit.text = it }
                }
                launch {
                    viewModel.amountSpendStatus.collect {
                        binding.budgetDetailsSpendHeader.text = when (it) {
                            AmountSpend.Spend -> getString(R.string.budget_details_spend)
                            AmountSpend.Earned -> getString(R.string.budget_details_earned)
                            else -> ""
                        }
                    }
                }
                launch {
                    combine(mainCurrency, viewModel.amountSpend) { currency, limit ->
                        currency.amountToText(limit)
                    }.collect { binding.budgetDetailsSpend.text = it }
                }
                launch {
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
                launch {
                    combine(mainCurrency, viewModel.amountLeft) { currency, limit ->
                        currency.amountToText(limit)
                    }.collect { binding.budgetDetailsLeft.text = it }
                }
                launch {
                    viewModel.progress().collect { x: Double ->
                        binding.budgetDetailsProgress.progress = x.toInt()
                        binding.budgetDetailsPercent.text =
                            String.format(Locale.getDefault(), "%.2f%%", x)
                    }
                }
                launch {
                    viewModel.transactions().collect {
                        adapter?.submitData(it)
                    }
                }
                launch {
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
                launch {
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
                launch {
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
    }

    @Composable
    override fun ComposableContent() {
        val info by viewModel.budgetInfo.collectAsState()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            BudgetInfo(info = info)
        }
    }

    @Composable
    fun BudgetInfo(info: BudgetInfoModel?) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = if (info?.periodEnd != null)
                    stringResource(
                        id = R.string.budget_details_period,
                        info.periodStart,
                        info.periodEnd
                    )
                else
                    info?.periodStart ?: "",
                style = MaterialTheme.typography.bodyLarge
            )

            NameValueRow(stringResource(id = R.string.budget_limit), info?.limit ?: "")

            NameValueRow(
                name = when (info?.spendStatus) {
                    AmountSpend.Spend -> stringResource(R.string.budget_details_spend)
                    AmountSpend.Earned -> stringResource(R.string.budget_details_earned)
                    else -> "?"
                },
                value = info?.spend ?: ""
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ValueText(
                    text = String.format("%.2f%%", (info?.spendPart ?: 0f) * 100),
                )
            }

            NameValueRow(
                when (info?.leftStatus) {
                    AmountLeft.SpendOverdraft -> stringResource(R.string.budget_details_spend_overdraft)
                    AmountLeft.Left -> stringResource(R.string.budget_details_left)
                    AmountLeft.OverEarned -> stringResource(R.string.budget_details_over_earned)
                    AmountLeft.NotEarned -> stringResource(R.string.budget_details_not_earned)
                    else -> "?"
                },
                info?.left ?: ""
            )

            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                progress = info?.spendPart ?: 0f
            )
        }
    }

    @Composable
    fun NameValueRow(name: String, value: String) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            NameText(name)
            ValueText(value)
        }
    }

    @Composable
    fun NameText(text: String) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium
        )
    }

    @Composable
    fun ValueText(text: String) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium
        )
    }

    @Preview
    @Composable
    fun PreviewBudgetInfo() {
        AppTheme {
            BudgetInfo(
                BudgetInfoModel(
                    name = "Some budget",
                    periodStart = "May 2023",
                    periodEnd = "July 2023",
                    limit = "$100,000",
                    spendStatus = AmountSpend.Spend,
                    spend = "$89,211.12",
                    spendPart = .8912f,
                    leftStatus = AmountLeft.NotEarned,
                    left = "$23,123.45"
                )
            )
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
