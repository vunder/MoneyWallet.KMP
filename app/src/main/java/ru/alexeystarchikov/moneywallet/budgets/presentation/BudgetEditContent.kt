package ru.alexeystarchikov.moneywallet.budgets.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BudgetEditContent(
    name: String,
    onNameChanged: (String) -> Unit,
    type: BudgetType,
    onTypeChanged: (BudgetType) -> Unit,
    limit: String,
    onLimitClick: () -> Unit,
    categories: ImmutableList<Category>,
    onCategoriesClick: () -> Unit,
    startDay: Int,
    onStartDayChanged: (Int) -> Unit,
    endDay: Int,
    onEndDayChanged: (Int) -> Unit,
    projects: ImmutableList<Project>,
    onProjectsClick: () -> Unit,
    accounts: ImmutableList<Account>,
    onAccountsClick: () -> Unit,
    receivers: ImmutableList<Receiver>,
    onReceiversClick: () -> Unit
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
    ) {
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = name,
            onValueChange = onNameChanged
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
        Button(onClick = onLimitClick) {
            Text(
                text = limit,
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
            categories = persistentListOf(),
            onCategoriesClick = {},
            startDay = 1,
            onStartDayChanged = {},
            endDay = 5,
            onEndDayChanged = {},
            projects = persistentListOf(),
            onProjectsClick = {},
            accounts = persistentListOf(),
            onAccountsClick = {},
            receivers = persistentListOf(),
            onReceiversClick = {}
        )
    }
}
