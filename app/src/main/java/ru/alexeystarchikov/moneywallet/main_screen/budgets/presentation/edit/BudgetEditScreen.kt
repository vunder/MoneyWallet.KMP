package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel

@Composable
fun BudgetEditScreen(
    viewModel: BudgetEditViewModel,
    onLimitRequest: () -> Unit,
    onCategoriesClick: () -> Unit,
    onDateRangeClick: () -> Unit,
    onProjectsClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onReceiversClick: () -> Unit,
    onGoBack: () -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                viewModel.save()
                onGoBack()
            }) {
                Icon(imageVector = Icons.Default.Save, contentDescription = null)
            }
        }
    ) { contentPadding ->
        var name = viewModel.name
        val type by viewModel.type.collectAsState()
        val limit by viewModel.limitText.collectAsState()
        val categories by viewModel.categoriesText.collectAsState()
        val dateRange by viewModel.dateRangeText.collectAsState()
        val projects by viewModel.projectsText.collectAsState()
        val localContext = LocalContext.current
        val projectsText = remember(projects) {
            projects.replace(
                "<NULL_PROJECT>",
                localContext.getString(R.string.budget_projects_empty)
            )
        }
        val accounts by viewModel.accountsText.collectAsState()
        val receivers by viewModel.receiversText.collectAsState()
        val receiversText = remember(receivers) {
            receivers.replace(
                "<NULL_RECEIVER>",
                localContext.getString(R.string.budget_receivers_empty)
            )
        }

        BudgetEditContent(
            modifier = Modifier.padding(contentPadding),
            name = name,
            onNameChanged = { name = it },
            type = type,
            onTypeChanged =  viewModel::setType,
            limit = limit,
            onLimitClick = onLimitRequest,
            categories = categories,
            onCategoriesClick = onCategoriesClick,
            dateRange = dateRange,
            onDateRangeClick = onDateRangeClick,
            projects = projectsText,
            onProjectsClick = onProjectsClick,
            accounts = accounts,
            onAccountsClick = onAccountsClick,
            receivers = receiversText,
            onReceiversClick = onReceiversClick
        )
    }
}
