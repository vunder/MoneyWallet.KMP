package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.total
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.StatisticsModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun BudgetStatisticsRow(row: StatisticsModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = row.period.ifBlank { stringResource(Res.string.total) },
            color = MaterialTheme.colorScheme.onSurface
        )
        Row {
            if (row.amount.isNotBlank())
                Text(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    text = row.amount,
                    color = MaterialTheme.colorScheme.onSurface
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
fun PreviewBudgetStatisticsRow() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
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
