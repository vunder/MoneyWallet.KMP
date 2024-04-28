package ru.alexeystarchikov.moneywallet.main_screen.budgets

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.BudgetInfo
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.BudgetStatisticsRow
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details.NameValueRow
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionsGroupDayHeader
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.viewModels.BudgetDetailsViewModel
import java.util.UUID

@AndroidEntryPoint
class BudgetDetailsActivity : ComposableActivityBase() {
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun ScreenContent() {
        val viewModel = hiltViewModel<BudgetDetailsViewModel>()

        val budgetId = intent?.extras?.getUUID(EXTRA_BUDGET_ID) ?: emptyGuid()
        viewModel.setBudgetId(budgetId)

        val info by viewModel.budgetInfo.collectAsState(initial = null)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        info?.let {
                            Text(
                                text = stringResource(
                                    R.string.budget_details_title,
                                    it.name.replace("\"", "\\\"")
                                )
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
//                            if (!navController.popBackStack())
                            onBackPressedDispatcher.onBackPressed()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    TODO("Not implemented")
//                    val budgetIntent = BudgetActivity.newIntent(this, budgetId)
//                    startActivity(budgetIntent)
                }) {
                    Icon(Icons.Default.Edit, "")
                }
            }
        ) { innerPaddings ->
            val statistics by viewModel.statistics.collectAsState(initial = emptyList())
            val periodsInfo by viewModel.infoWithPeriods.collectAsState()
            val transactions = viewModel.transactions.collectAsLazyPagingItems()

            LazyColumn(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                info?.let {
                    item {
                        BudgetInfo(info = it)
                    }
                }

                item {
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                }
                items(items = statistics) { BudgetStatisticsRow(it) }

                periodsInfo?.let {
                    if (it.first != AmountLeft.Unknown && it.second.isNotBlank()) {
                        item {
                            NameValueRow(
                                name = when (it.first) {
                                    AmountLeft.SpendOverdraft -> stringResource(R.string.budget_details_spend_overdraft)
                                    AmountLeft.Left -> stringResource(R.string.budget_details_left)
                                    AmountLeft.OverEarned -> stringResource(R.string.budget_details_over_earned)
                                    AmountLeft.NotEarned -> stringResource(R.string.budget_details_not_earned)
                                    else -> ""
                                },
                                value = it.second
                            )
                        }
                    }
                }

                if (transactions.itemCount > 0)
                    item {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }
//                if (transactions.isNotEmpty()) {
//                    item {
//                        Text(text = stringResource(id = R.string.prefs_transactions))
//                    }
//                }
                items(
                    count = transactions.itemCount,
                    key = {
                        when (val item = transactions[it]) {
                            is TransactionUiModel.SeparatorUiModel -> item.text
                            is TransactionUiModel.DataUiModel -> item.id
                            else -> it
                        }
                    },
                    contentType = {
                        when (transactions[it]) {
                            is TransactionUiModel.SeparatorUiModel -> 0
                            is TransactionUiModel.DataUiModel -> 1
                            else -> 2
                        }
                    }
                ) { index ->
                    when (val item = transactions[index]) {
                        is TransactionUiModel.SeparatorUiModel ->
                            TransactionsGroupDayHeader(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItemPlacement(),
                                text = item.text
                            )

                        is TransactionUiModel.DataUiModel ->
                            TransactionListItem(
                                item = item,
                                onClick = {
                                    startActivity(
                                        TransactionActivity.newIntent(
                                            this@BudgetDetailsActivity,
                                            item.id
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .animateItemPlacement()
                            )

                        else ->
                            Text(
                                modifier = Modifier.animateItemPlacement(),
                                text = "TRANSACTION PLACEHOLDER"
                            )
                    }
                }
//                items(
//                    count = transactions.itemCount,
//                    key = { transactions[it]?.id ?: UUID.randomUUID() }
//                ) { index ->
//                    transactions[index]?.let { item ->
//                        TransactionListItem(
//                            item = item,
//                            onClick = {
//                                startActivity(
//                                    TransactionActivity.newIntent(
//                                        this@BudgetDetailsActivity,
//                                        item.id
//                                    )
//                                )
//                            }
//                        )
//                    }
//                }
            }
        }
    }

    companion object {
        private val EXTRA_BUDGET_ID = BudgetDetailsActivity::class.java.name + "BUDGET_ID"

        fun newIntent(packageContext: Context, budgetId: UUID): Intent {
            val intent = Intent(packageContext, BudgetDetailsActivity::class.java)
            intent.putUUID(EXTRA_BUDGET_ID, budgetId)
            return intent
        }
    }
}
