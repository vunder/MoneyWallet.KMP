package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_accounts
import moneywallet.composeapp.generated.resources.budget_accounts_any
import kotlinx.datetime.LocalDate
import moneywallet.composeapp.generated.resources.budget_categories
import moneywallet.composeapp.generated.resources.budget_categories_all_expenses
import moneywallet.composeapp.generated.resources.budget_categories_empty_title
import moneywallet.composeapp.generated.resources.budget_date_range
import moneywallet.composeapp.generated.resources.budget_limit
import moneywallet.composeapp.generated.resources.budget_name
import moneywallet.composeapp.generated.resources.budget_projects
import moneywallet.composeapp.generated.resources.budget_projects_any
import moneywallet.composeapp.generated.resources.budget_receivers
import moneywallet.composeapp.generated.resources.budget_receivers_any
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.TagsComponent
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
    projects: String,
    onProjectsClick: () -> Unit,
    accounts: String,
    onAccountsClick: () -> Unit,
    receivers: String,
    onReceiversClick: () -> Unit,
    tags: ImmutableList<String>,
    allTags: ImmutableList<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    isTypeEditable: Boolean = true,
    periodStart: LocalDate = LocalDate(2000, 1, 1),
    periodEnd: LocalDate = LocalDate(2000, 1, 1),
    onPeriodStartChanged: (LocalDate) -> Unit = {},
    onPeriodEndChanged: (LocalDate) -> Unit = {}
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
            label = { Text(stringResource(Res.string.budget_name)) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            )
        )

        Spacer(Modifier.size(8.dp))

        BudgetTypeSelector(
            type,
            onTypeChanged,
            enabled = isTypeEditable
        )

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(Res.string.budget_limit),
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
            text = stringResource(Res.string.budget_categories),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onCategoriesClick) {
            Text(
                text = categories.ifEmpty {
                    stringResource(
                        if (type == BudgetType.OneTime)
                            Res.string.budget_categories_all_expenses
                        else
                            Res.string.budget_categories_empty_title
                    )
                },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.size(8.dp))

        if (type == BudgetType.OneTime) {
            BudgetPeriodSelector(
                start = periodStart,
                end = periodEnd,
                onStartChanged = onPeriodStartChanged,
                onEndChanged = onPeriodEndChanged
            )
        } else {
            Text(
                text = stringResource(Res.string.budget_date_range),
                color = MaterialTheme.colorScheme.onSurface
            )
            ElevatedButton(onClick = onDateRangeClick) {
                Text(
                    text = dateRange,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(Res.string.budget_projects),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onProjectsClick) {
            Text(
                text = projects.ifEmpty { stringResource(Res.string.budget_projects_any) },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(Res.string.budget_accounts),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onAccountsClick) {
            Text(
                text = accounts.ifEmpty { stringResource(Res.string.budget_accounts_any) },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.size(8.dp))

        Text(
            text = stringResource(Res.string.budget_receivers),
            color = MaterialTheme.colorScheme.onSurface
        )
        ElevatedButton(onClick = onReceiversClick) {
            Text(
                text = receivers.ifEmpty { stringResource(Res.string.budget_receivers_any) },
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

//        Spacer(Modifier.size(8.dp))

        TagsComponent(
            modifier = Modifier.fillMaxWidth(),
            tags = tags,
            allTags = allTags,
            onAddTag = onAddTag,
            onRemoveTag = onRemoveTag
        )
    }
}

@Preview
@Composable
private fun PreviewBudgetEditContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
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
            projects = "",
            onProjectsClick = {},
            accounts = "",
            onAccountsClick = {},
            receivers = "",
            onReceiversClick = {},
            tags = persistentListOf("111", "aaa", "ccc"),
            allTags = persistentListOf(),
            onAddTag = {},
            onRemoveTag = {}
        )
    }
}
