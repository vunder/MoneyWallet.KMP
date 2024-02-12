package ru.alexeystarchikov.moneywallet.budgets.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.budgets.domain.AmountSpend
import ru.alexeystarchikov.moneywallet.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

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
            progress = { info.spendPart },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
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
