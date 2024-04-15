package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.TransactionListActivity
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.ExpenseCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.IncomeCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.TotalCard
import ru.alexeystarchikov.moneywallet.models.ReviewType
import java.math.BigDecimal

@Composable
fun CardsContent(state: DashboardValuesState) {
    val localContext = LocalContext.current

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            val cardModifier = Modifier
                .weight(.5f)
                .padding(8.dp)
            IncomeCard(
                modifier = cardModifier,
                title = "Dec 1",
                value = state.currency.amountToText(state.dailyIncome.current),
                onClick = {
                    localContext.startActivity(
                        TransactionListActivity.newIntent(
                            localContext,
                            ReviewType.DayIncome
                        )
                    )
                }
            )
            val de: Float by animateFloatAsState(state.dailyExpense.current.toFloat())
            ExpenseCard(
                modifier = cardModifier,
                title = "Dec 1",
                value = state.currency.amountToText(BigDecimal(de.toDouble())),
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

        Row {
            val cardModifier = Modifier
                .weight(.5f)
                .padding(8.dp)
            IncomeCard(
                modifier = cardModifier,
                title = "Week 15",
                value = state.currency.amountToText(state.weeklyIncome.current),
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
                value = state.currency.amountToText(state.weeklyExpense.current),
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

        Row {
            val cardModifier = Modifier
                .weight(.5f)
                .padding(8.dp)
            IncomeCard(
                modifier = cardModifier,
                title = "Dec 2023",
                value = state.currency.amountToText(state.monthlyIncome.current),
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
                value = state.currency.amountToText(state.monthlyExpense.current),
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

        if (state.showAnnualValue) {
            Row {
                val cardModifier = Modifier
                    .weight(.5f)
                    .padding(8.dp)
                IncomeCard(
                    modifier = cardModifier,
                    title = "2023",
                    value = state.currency.amountToText(state.yearlyIncome.current),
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
                    value = state.currency.amountToText(state.yearlyExpense.current),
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

        TotalCard(
            modifier = Modifier.padding(8.dp),
            value = state.currency.amountToText(state.total.current),
            onClick = {
                localContext.startActivity(
                    TransactionListActivity.newIntent(localContext, ReviewType.Total)
                )
            }
        )
    }
}
