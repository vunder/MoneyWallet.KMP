package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import moneywallet.projection.generated.resources.Res
import moneywallet.projection.generated.resources.projection
import moneywallet.projection.generated.resources.projection_budgets
import moneywallet.projection.generated.resources.projection_budget_type_monthly
import moneywallet.projection.generated.resources.projection_budget_type_weekly
import moneywallet.projection.generated.resources.projection_budget_type_yearly
import moneywallet.projection.generated.resources.projection_budget_type_one_time
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.projection.application.ProjectionViewModel
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionSummaryModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectionScreen(
    viewModel: ProjectionViewModel,
    onGoBack: () -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(), // for iOS
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(Res.string.projection)) },
                navigationIcon = { BackNavigationButton(onClick = onGoBack) },
                actions = {
                    ProjectionSliderMenu(viewModel.period, viewModel::setFactor)
                }
            )
        }
    ) { innerPaddings ->
        val state by viewModel.uiState.collectAsState(ProjectionSummaryModel.EMPTY to emptyList())
        val summary = state.first
        val projection = state.second
        LazyColumn(modifier = Modifier.fillMaxSize().padding(innerPaddings)) {
            if (summary != ProjectionSummaryModel.EMPTY) {
                item {
                    ProjectionSummary(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        projectedTotal = summary.total,
                        projectedBalance = summary.balance
                    )
                }
            }
            projection.forEach { pair ->
                val group = pair.first
                val items = pair.second
                stickyHeader {
                    ProjectionGroupItem(
                        modifier = Modifier
                            .fillMaxWidth(),
                        title = group.monthTitle,
                        amount = group.amount,
                        balance = group.balance
                    )
                }
                items(items.size) {
                    val item = items[it]
                    ProjectionItem(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = {})
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        date = item.date,
                        year = item.year,
                        source = item.source.text(),
                        dest = item.dest.text(),
                        receiver = item.receiver,
                        project = item.project,
                        memo = item.memo,
                        amount = item.amount,
                        account = item.account,
                        balance = item.balance
                    )
                }
                if (group.budgetContributions.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp)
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
                                    text = group.budgetAmount,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            group.budgetContributions.forEach { budget ->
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
            if (summary != ProjectionSummaryModel.EMPTY) {
                item {
                    ProjectionSummary(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        projectedTotal = summary.total,
                        projectedBalance = summary.balance
                    )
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
