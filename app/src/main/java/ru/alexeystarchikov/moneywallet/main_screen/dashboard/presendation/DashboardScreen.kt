package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.TransactionListActivity
import ru.alexeystarchikov.moneywallet.budgets.BudgetDetailsActivity
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.ExpenseCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.IncomeCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.TotalCard
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.ScheduledTransactionHistoryActivity
import java.util.UUID

@Composable
fun DashboardScreen(
    showAnnualValues: Boolean,
    schedules: ImmutableList<ScheduleUiModel>,
    budgets: ImmutableList<BudgetUiModel>,
    hasAccounts: () -> Boolean
) {
    val localContext = LocalContext.current
    val lazyListState = rememberLazyListState()
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (hasAccounts()) {
                    noAccountsDialog = true
                } else {

                    val transactionIntent = TransactionActivity.newIntent(localContext)
                    localContext.startActivity(transactionIntent)
                }
            }) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { innerPaddings ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPaddings)
                .padding(16.dp),
            state = lazyListState
        ) {
            item {
                Row(Modifier.fillMaxWidth()) {
                    val cardModifier = Modifier
                        .weight(.5f)
                        .padding(8.dp)
                    IncomeCard(
                        modifier = cardModifier,
                        title = "Dec 1",
                        value = "$100.12",
                        onClick = {
                            localContext.startActivity(
                                TransactionListActivity.newIntent(
                                    localContext,
                                    ReviewType.DayIncome
                                )
                            )
                        }
                    )
                    ExpenseCard(
                        modifier = cardModifier,
                        title = "Dec 1",
                        value = "$-34.95",
                        onClick = {
                            localContext.startActivity(
                                TransactionListActivity.newIntent(
                                    localContext,
                                    ReviewType.DayExpense
                                )
                            )
                        }
                    )
                }
            }
            item {
                Row {
                    val cardModifier = Modifier
                        .weight(.5f)
                        .padding(8.dp)
                    IncomeCard(
                        modifier = cardModifier,
                        title = "Week 15",
                        value = "$100.12",
                        onClick = {
                            localContext.startActivity(
                                TransactionListActivity.newIntent(
                                    localContext,
                                    ReviewType.WeekIncome
                                )
                            )
                        }
                    )
                    ExpenseCard(
                        modifier = cardModifier,
                        title = "Week 15",
                        value = "$-184.84",
                        onClick = {
                            localContext.startActivity(
                                TransactionListActivity.newIntent(
                                    localContext,
                                    ReviewType.WeekExpense
                                )
                            )
                        }
                    )
                }
            }
            item {
                Row {
                    val cardModifier = Modifier
                        .weight(.5f)
                        .padding(8.dp)
                    IncomeCard(
                        modifier = cardModifier,
                        title = "Dec 2023",
                        value = "$230.12",
                        onClick = {
                            localContext.startActivity(
                                TransactionListActivity.newIntent(
                                    localContext,
                                    ReviewType.MonthIncome
                                )
                            )
                        }
                    )
                    ExpenseCard(
                        modifier = cardModifier,
                        title = "Dec 2023",
                        value = "$-784.17",
                        onClick = {
                            localContext.startActivity(
                                TransactionListActivity.newIntent(
                                    localContext,
                                    ReviewType.MonthExpense
                                )
                            )
                        }
                    )
                }
            }
            if (showAnnualValues) {
                item {
                    Row {
                        val cardModifier = Modifier
                            .weight(.5f)
                            .padding(8.dp)
                        IncomeCard(
                            modifier = cardModifier,
                            title = "2023",
                            value = "$230.12",
                            onClick = {
                                localContext.startActivity(
                                    TransactionListActivity.newIntent(
                                        localContext,
                                        ReviewType.YearIncome
                                    )
                                )
                            }
                        )
                        ExpenseCard(
                            modifier = cardModifier,
                            title = "2023",
                            value = "$-784.17",
                            onClick = {
                                localContext.startActivity(
                                    TransactionListActivity.newIntent(
                                        localContext,
                                        ReviewType.YearExpense
                                    )
                                )
                            }
                        )
                    }
                }
            }
            item {
                TotalCard(
                    modifier = Modifier.padding(8.dp),
                    value = "$11873.66",
                    onClick = {
                        localContext.startActivity(
                            TransactionListActivity.newIntent(localContext, ReviewType.Total)
                        )
                    }
                )
            }

            if (schedules.isNotEmpty()) {
                item {
                    Spacer(Modifier.size(8.dp))
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        text = stringResource(id = R.string.title_schedule),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
                items(items = schedules, key = { it.id }) {
                    ScheduleItem(
                        modifier = Modifier.padding(bottom = 8.dp),
                        item = it,
                        onClick = {
                            localContext.startActivity(
                                ScheduledTransactionHistoryActivity.newIntent(localContext, it.id)
                            )
                        },
                        onLingClick = {}
                    )
                }
            }

            if (budgets.isNotEmpty()) {
                item {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        text = stringResource(id = R.string.title_budgets),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
                items(items = budgets, key = { it.id }) {
                    BudgetItem(
                        modifier = Modifier.padding(4.dp),
                        name = it.name,
                        balance = it.balanceText,
                        percent = it.percent,
                        onClick = {
                            val intent = BudgetDetailsActivity.newIntent(localContext, it.id)
//                            // defining transition animation
//                            val activityOptions =
//                                ActivityOptionsCompat.makeSceneTransitionAnimation(
//                                    requireActivity(),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_name),
//                                        "name"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_balance),
//                                        "balance"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_percent),
//                                        "percent"
//                                    ),
//                                    androidx.core.util.Pair(
//                                        view.findViewById(R.id.budget_progress),
//                                        "progress"
//                                    ),
//                                )
//                            startActivity(intent, activityOptions.toBundle())
                            localContext.startActivity(intent)
                        }
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewDashboardScreen() {
    AppTheme {
        DashboardScreen(
            showAnnualValues = true,
            schedules = persistentListOf(
                ScheduleUiModel(id = UUID.randomUUID()),
                ScheduleUiModel(id = UUID.randomUUID()),
                ScheduleUiModel(id = UUID.randomUUID())
            ),
            budgets = persistentListOf(
                BudgetUiModel.Empty.copy(
                    id = UUID.randomUUID(),
                    name = "Launch",
                    percent = .7f,
                    balanceText = "$-142.55"
                ),
                BudgetUiModel.Empty.copy(
                    id = UUID.randomUUID(),
                    name = "Fun",
                    percent = .12f,
                    balanceText = "$-10.55"
                )
            ),
            hasAccounts = { false }
        )
    }
}
