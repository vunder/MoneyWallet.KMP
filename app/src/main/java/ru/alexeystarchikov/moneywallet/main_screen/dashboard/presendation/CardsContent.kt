package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionListActivity
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValuesState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.ExpenseCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.IncomeCard
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.cards.TotalCard
import ru.alexeystarchikov.moneywallet.models.ReviewType

@Composable
fun CardsContent(state: DashboardValuesState) {
    val localContext = LocalContext.current

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            val cardModifier = Modifier
                .weight(.5f)
                .padding(8.dp)
            val di by animateBigDecimal(state.dailyIncome)
            IncomeCard(
                modifier = cardModifier,
                title = state.dailyTitle,
                value = { state.currency.amountToText(di) },
                onClick = {
                    localContext.startActivity(
                        TransactionListActivity.newIntent(
                            localContext,
                            ReviewType.DayIncome
                        )
                    )
                }
            )
            val de by animateBigDecimal(state.dailyExpense)
            ExpenseCard(
                modifier = cardModifier,
                title = state.dailyTitle,
                value = { state.currency.amountToText(de) },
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
            val wi by animateBigDecimal(state.weeklyIncome)
            IncomeCard(
                modifier = cardModifier,
                title = stringResource(id = R.string.review_week_text, state.weekNumber),
                value = { state.currency.amountToText(wi) },
                onClick = {
                    localContext.startActivity(
                        TransactionListActivity.newIntent(
                            localContext,
                            ReviewType.WeekIncome
                        )
                    )
                }
            )
            val we by animateBigDecimal(state.weeklyExpense)
            ExpenseCard(
                modifier = cardModifier,
                title = stringResource(id = R.string.review_week_text, state.weekNumber),
                value = { state.currency.amountToText(we) },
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
            val mi by animateBigDecimal(state.monthlyIncome)
            IncomeCard(
                modifier = cardModifier,
                title = state.monthTitle,
                value = { state.currency.amountToText(mi) },
                onClick = {
                    localContext.startActivity(
                        TransactionListActivity.newIntent(
                            localContext,
                            ReviewType.MonthIncome
                        )
                    )
                }
            )
            val me by animateBigDecimal(state.monthlyExpense)
            ExpenseCard(
                modifier = cardModifier,
                title = state.monthTitle,
                value = { state.currency.amountToText(me) },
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
                val yi by animateBigDecimal(state.yearlyIncome)
                IncomeCard(
                    modifier = cardModifier,
                    title = state.yearlyTitle,
                    value = { state.currency.amountToText(yi) },
                    onClick = {
                        localContext.startActivity(
                            TransactionListActivity.newIntent(
                                localContext,
                                ReviewType.YearIncome
                            )
                        )
                    }
                )
                val ye by animateBigDecimal(state.yearlyExpense)
                ExpenseCard(
                    modifier = cardModifier,
                    title = state.yearlyTitle,
                    value = { state.currency.amountToText(ye) },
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

        val t by animateBigDecimal(state.total)
        TotalCard(
            modifier = Modifier.padding(8.dp),
            value = { state.currency.amountToText(t) },
            onClick = {
                localContext.startActivity(
                    TransactionListActivity.newIntent(localContext, ReviewType.Total)
                )
            }
        )
    }
}
