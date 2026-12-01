package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import moneywallet.projection.generated.resources.Res
import moneywallet.projection.generated.resources.projection_budgets
import moneywallet.projection.generated.resources.projection_budget_type_monthly
import moneywallet.projection.generated.resources.projection_budget_type_weekly
import moneywallet.projection.generated.resources.projection_budget_type_yearly
import moneywallet.projection.generated.resources.projection_budget_type_one_time
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountTransactionUiModel
import ru.alexeystarchikov.moneywallet.accounts.presentation.details.AccountTransactionListItem

@Composable
fun AccountProjectionContent(
    modifier: Modifier = Modifier,
    projection: ImmutableList<Pair<ProjectionModel.ProjectionHeader, ImmutableList<AccountTransactionUiModel.DataUiModel>>>
) {
    LazyColumn(modifier = modifier) {
        projection.forEach { projectionInfo ->
            val header = projectionInfo.first
            val list = projectionInfo.second
            stickyHeader(key = header.date) {
                ProjectionGroupItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    title = header.date,
                    amount = header.amount,
                    balance = header.balance
                )
            }

            items(items = list, key = { it.id }) { projectionItem ->
                AccountTransactionListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .animateItem(),
                    item = projectionItem
                )
            }

            if (header.budgetContributions.isNotEmpty()) {
                item(key = "${header.date}-budgets") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(Res.string.projection_budgets),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = header.budgetAmount,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        header.budgetContributions.forEach { budget ->
                            val budgetTypeText = if (budget.type != BudgetType.Monthly)
                                " [${budgetTypeLabel(budget.type)}]"
                            else
                                ""
                            val budgetLimitText = if (budget.limitAmount != null)
                                " ${budget.limitAmount}"
                            else
                                ""
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = budget.name + budgetTypeText + budgetLimitText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = budget.amount,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun budgetTypeLabel(type: BudgetType): String = when (type) {
    BudgetType.Weekly -> stringResource(Res.string.projection_budget_type_weekly)
    BudgetType.Monthly -> stringResource(Res.string.projection_budget_type_monthly)
    BudgetType.Yearly -> stringResource(Res.string.projection_budget_type_yearly)
    BudgetType.OneTime -> stringResource(Res.string.projection_budget_type_one_time)
}

@Preview
@Composable
private fun PreviewAccountProjectionContent() {
    AppTheme {
        AccountProjectionContent(
            projection = persistentListOf()
        )
    }
}
