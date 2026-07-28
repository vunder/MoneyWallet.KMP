package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ProfitAndLossInsightsRow(
    modifier: Modifier,
    netValue: String,
    incomeValue: String,
    expenseValue: String,
    compareValue: String,
    savingsRateValue: String,
    bestValue: String,
    worstValue: String,
    netPositive: Boolean,
    comparePositive: Boolean?,
    onNetClick: (() -> Unit)? = null,
    onIncomeClick: (() -> Unit)? = null,
    onExpenseClick: (() -> Unit)? = null,
    onCompareClick: (() -> Unit)? = null,
    onBestClick: (() -> Unit)? = null,
    onWorstClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Net",
            value = netValue,
            valueColor =
                if (netPositive)
                    ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                else
                    ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor,
            onClick = onNetClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Income",
            value = incomeValue,
            valueColor = ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor,
            onClick = onIncomeClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Expense",
            value = expenseValue,
            valueColor = ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor,
            onClick = onExpenseClick
        )
        InsightTile(
            modifier = Modifier.width(170.dp),
            title = "vs Prev",
            value = compareValue,
            valueColor =
                when (comparePositive) {
                    true -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                    false -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
                    null -> MaterialTheme.colorScheme.onSurface
                },
            onClick = onCompareClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Savings",
            value = savingsRateValue
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Best",
            value = bestValue,
            onClick = onBestClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Worst",
            value = worstValue,
            onClick = onWorstClick
        )
    }
}

@Composable
fun ReportInsightsRow(
    modifier: Modifier,
    currentValue: String,
    bestValue: String,
    worstValue: String,
    rangeValue: String,
    changeValue: String,
    isPositiveChange: Boolean?,
    onCurrentClick: (() -> Unit)? = null,
    onChangeClick: (() -> Unit)? = null,
    onBestClick: (() -> Unit)? = null,
    onWorstClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Now",
            value = currentValue,
            onClick = onCurrentClick
        )
        InsightTile(
            modifier = Modifier.width(170.dp),
            title = "Change",
            value = changeValue,
            valueColor =
                when (isPositiveChange) {
                    true -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                    false -> ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
                    null -> MaterialTheme.colorScheme.onSurface
                },
            onClick = onChangeClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Best",
            value = bestValue,
            onClick = onBestClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Worst",
            value = worstValue,
            onClick = onWorstClick
        )
        InsightTile(
            modifier = Modifier.width(136.dp),
            title = "Range",
            value = rangeValue
        )
    }
}

@Composable
private fun InsightTile(
    modifier: Modifier,
    title: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier =
            if (onClick != null)
                modifier.clickable(onClick = onClick)
            else
                modifier,
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = valueColor,
                    fontWeight = FontWeight.Medium
                )
            }
            if (onClick != null) {
                Text(
                    text = ">",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewReportInsightsRow() {
    AppTheme {
        ReportInsightsRow(
            modifier = Modifier,
            currentValue = "82,451 USD",
            bestValue = "90,130 USD",
            worstValue = "62,014 USD",
            rangeValue = "28,116 USD",
            changeValue = "+1,402 USD (+1.7%)",
            isPositiveChange = true
        )
    }
}

@Preview
@Composable
private fun PreviewProfitAndLossInsightsRow() {
    AppTheme {
        ProfitAndLossInsightsRow(
            modifier = Modifier,
            netValue = "+4,520 USD",
            incomeValue = "+8,300 USD",
            expenseValue = "-3,780 USD",
            compareValue = "+640 USD (+16.5%)",
            savingsRateValue = "+54.5%",
            bestValue = "+5,230 USD",
            worstValue = "-1,420 USD",
            netPositive = true,
            comparePositive = true
        )
    }
}
