package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BudgetEditContent(
    modifier: Modifier = Modifier,
    name: String,
    onNameChanged: (String) -> Unit,
    type: BudgetType,
    onTypeChanged: (BudgetType) -> Unit,
    limit: String,
    onLimitClick: () -> Unit,
    categories: String,
    onCategoriesClick: () -> Unit,
    dateRange: String,
    onDateRangeClick: () -> Unit,
    projects: ImmutableList<Project?>,
    onProjectsClick: () -> Unit,
    accounts: ImmutableList<Account>,
    onAccountsClick: () -> Unit,
    receivers: ImmutableList<Receiver?>,
    onReceiversClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = onNameChanged,
            label = {Text(stringResource(id = R.string.budget_name))}
        )

        Spacer(Modifier.size(8.dp))

        BudgetTypeSelector(
            type,
            mapOf(
                BudgetType.Weekly to stringResource(id = R.string.budget_type_weekly),
                BudgetType.Monthly to stringResource(id = R.string.budget_type_monthly),
                BudgetType.Yearly to stringResource(id = R.string.budget_type_yearly)
            ),
            onTypeChanged
        )

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(id = R.string.budget_limit),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onLimitClick) {
            Text(
                text = limit,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(id = R.string.budget_categories),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onCategoriesClick) {
            Text(
                text = if (categories.isEmpty()) {
                    stringResource(id = R.string.budget_categories_empty_title)
                } else {
                    categories
                },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(id = R.string.budget_date_range),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onDateRangeClick) {
            Text(
                text = dateRange,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.size(8.dp))
        val localContext = LocalContext.current

        Text(
            text = stringResource(id = R.string.budget_projects),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onProjectsClick) {
            Text(
                text = if (projects.isEmpty()) {
                    stringResource(id = R.string.budget_projects_any)
                } else {
                    val projectNames = ArrayList<String>()
                    if (projects.contains(null)) {
                        projectNames.add(localContext.getString(R.string.budget_projects_empty))
                    }
                    projectNames.addAll(projects.mapNotNull { it?.name })
                    projectNames.joinToString(", ")
                },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(id = R.string.budget_accounts),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onAccountsClick) {
            Text(
                text = if (accounts.isEmpty()) {
                    stringResource(id = R.string.budget_accounts_any)
                } else {
                    accounts.joinToString(", ") { it.name }
                },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(id = R.string.budget_receivers),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onReceiversClick) {
            Text(
                text = if (receivers.isEmpty()) {
                    stringResource(id = R.string.budget_receivers_any)
                } else {
                    val receiverNames = ArrayList<String>()
                    if (receivers.contains(null)) {
                        receiverNames.add(localContext.getString(R.string.budget_receivers_empty))
                    }
                    receiverNames.addAll(projects.mapNotNull { it?.name })
                    receiverNames.joinToString(", ")
                },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewBudgetEditContent() {
    AppTheme {
        BudgetEditContent(
            name = "Weekly lunch",
            onNameChanged = {},
            type = BudgetType.Weekly,
            onTypeChanged = {},
            limit = "$1,234.567.89",
            onLimitClick = {},
            categories = "",
            onCategoriesClick = {},
            dateRange = "1 - 31",
            onDateRangeClick = {},
            projects = persistentListOf(),
            onProjectsClick = {},
            accounts = persistentListOf(),
            onAccountsClick = {},
            receivers = persistentListOf(),
            onReceiversClick = {}
        )
    }
}
