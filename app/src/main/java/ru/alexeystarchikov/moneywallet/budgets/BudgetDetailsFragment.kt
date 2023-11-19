package ru.alexeystarchikov.moneywallet.budgets

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.activityViewModels
import androidx.preference.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountSpend
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

@AndroidEntryPoint
class BudgetDetailsFragment : ComposableFragmentBase() {
    private val viewModel: BudgetDetailsViewModel by activityViewModels()
    private lateinit var _dateFormat: SimpleDateFormat
    private val _timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private var _showTime = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.setBudgetId(requireArguments().getUUID(ARG_BUDGET_ID))
        viewModel.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
        _dateFormat = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(requireContext()),
            Locale.getDefault()
        )
        _showTime = PreferenceManager.getDefaultSharedPreferences(requireContext())
            .getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
    }

//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        super.onViewCreated(view, savedInstanceState)
//
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                launch {
//                    viewModel.leftWithPeriodsHeader.collect {
//                        binding.leftWithPeriodsTitle.text = when (it) {
//                            AmountLeft.SpendOverdraft -> getString(R.string.budget_details_spend_overdraft)
//                            AmountLeft.Left -> getString(R.string.budget_details_left)
//                            AmountLeft.OverEarned -> getString(R.string.budget_details_over_earned)
//                            AmountLeft.NotEarned -> getString(R.string.budget_details_not_earned)
//                            else -> ""
//                        }
//
//                        binding.leftWithPeriodsTitle.visibility =
//                            if (it == AmountLeft.Unknown) View.GONE else View.VISIBLE
//                    }
//                }
//                launch {
//                    combine(mainCurrency, viewModel.leftWithPeriodsValue) { currency, value ->
//                        if (value != null) {
//                            binding.leftWithPeriodsValue.visibility = View.VISIBLE
//                            binding.leftWithPeriodsValue.text =
//                                (if (value >= BigDecimal.ZERO) "+" else "-") + currency.amountToText(
//                                    value.abs()
//                                )
//                            binding.leftWithPeriodsValue.setTextColor(
//                                ContextCompat.getColor(
//                                    requireContext(),
//                                    if (value >= BigDecimal.ZERO) R.color.amountPositive else R.color.amountNegative
//                                )
//                            )
//                        } else {
//                            binding.leftWithPeriodsValue.visibility = View.GONE
//                        }
//                    }.collect {}
//                }
//            }
//        }
//    }

    @Composable
    override fun ComposableContent() {
        val info by viewModel.budgetInfo.collectAsState(initial = null)

        Scaffold(
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    val budgetIntent =
                        BudgetActivity.newIntent(context, requireArguments().getUUID(ARG_BUDGET_ID))
                    startActivity(budgetIntent)
                }) {
                    Icon(Icons.Default.Edit, "")
                }
            }
        ) { innerPaddings ->
            Column(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (info != null) {
                    val actionBar = (activity as? SingleFragmentActivity)?.supportActionBar
                    actionBar?.title = stringResource(
                        R.string.budget_details_title,
                        info!!.name.replace("\"", "\\\"")
                    )

                    BudgetInfo(info = info!!)
                }

                val statistics by viewModel.statistics.collectAsState(initial = emptyList())
                Spacer(modifier = Modifier.padding(top = 8.dp))
                statistics.forEach { BudgetStatisticsRow(it) }

                val inf by viewModel.infoWithPeriods.collectAsState()
                if (inf != null && inf!!.first != AmountLeft.Unknown && inf!!.second.isNotBlank()) {
                    NameValueRow(
                        name = when (inf!!.first) {
                            AmountLeft.SpendOverdraft -> stringResource(R.string.budget_details_spend_overdraft)
                            AmountLeft.Left -> stringResource(R.string.budget_details_left)
                            AmountLeft.OverEarned -> stringResource(R.string.budget_details_over_earned)
                            AmountLeft.NotEarned -> stringResource(R.string.budget_details_not_earned)
                            else -> ""
                        },
                        value = inf!!.second
                    )
                }

                val transactions by viewModel.transactions.collectAsState(emptyList())
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
//                if (transactions.isNotEmpty()) {
//                    item {
//                        Text(text = stringResource(id = R.string.prefs_transactions))
//                    }
//                }
                    items(
                        items = transactions,
                        key = { it.transaction.id }
                    ) { item ->
                        TransactionListItem(
                            item = item,
                            formatDateProvider = { date -> _dateFormat.format(date) },
                            formatTimeProvider = if (_showTime) { time -> _timeFormat.format(time) } else null
                        ) {
                            startActivity(
                                TransactionActivity.newIntent(
                                    requireContext(),
                                    item.transaction.id
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun BudgetInfo(info: BudgetInfoModel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = if (info.periodEnd != null)
                    stringResource(
                        id = R.string.budget_details_period,
                        info.periodStart,
                        info.periodEnd
                    )
                else
                    info.periodStart,
                style = MaterialTheme.typography.bodyLarge
            )

            NameValueRow(stringResource(id = R.string.budget_limit), info.limit)

            NameValueRow(
                name = when (info.spendStatus) {
                    AmountSpend.Spend -> stringResource(R.string.budget_details_spend)
                    AmountSpend.Earned -> stringResource(R.string.budget_details_earned)
                    else -> "?"
                },
                value = info.spend
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ValueText(
                    text = String.format("%.2f%%", info.spendPart * 100),
                )
            }

            NameValueRow(
                when (info.leftStatus) {
                    AmountLeft.SpendOverdraft -> stringResource(R.string.budget_details_spend_overdraft)
                    AmountLeft.Left -> stringResource(R.string.budget_details_left)
                    AmountLeft.OverEarned -> stringResource(R.string.budget_details_over_earned)
                    AmountLeft.NotEarned -> stringResource(R.string.budget_details_not_earned)
                    else -> "?"
                },
                info.left
            )

            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                progress = info.spendPart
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

    @Composable
    fun BudgetStatisticsRow(row: StatisticsModel) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = row.period.ifBlank { stringResource(id = R.string.total) })
            Row {
                if (row.amount.isNotBlank())
                    Text(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        text = row.amount
                    )
                Text(
                    text = row.amountDiff,
                    color = if (row.isDiffPositive)
                        customColors.amountPositiveColor
                    else
                        customColors.amountNegativeColor
                )
            }
        }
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

    @Preview
    @Composable
    fun PreviewBudgetStatisticsRow() {
        AppTheme {
            BudgetStatisticsRow(
                StatisticsModel(
                    "01.11 - 30.11",
                    "$100.10",
                    "+$3.99",
                    isDiffPositive = true
                )
            )
        }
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
