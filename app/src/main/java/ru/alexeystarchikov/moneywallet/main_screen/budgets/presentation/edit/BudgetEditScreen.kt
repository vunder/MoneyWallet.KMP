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
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.persistentListOf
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
        var type = viewModel.type
        val limit by viewModel.limitText.collectAsState()
        val categories by viewModel.categoriesText.collectAsState()

        BudgetEditContent(
            modifier = Modifier.padding(contentPadding),
            name = name,
            onNameChanged = { name = it },
            type = type,
            onTypeChanged = { type = it },
            limit = limit,
            onLimitClick = onLimitRequest,
            categories = categories,
            onCategoriesClick = onCategoriesClick,
            dateRange = "",
            onDateRangeClick = onDateRangeClick,
            projects = persistentListOf(),
            onProjectsClick = onProjectsClick,
            accounts = persistentListOf(),
            onAccountsClick = onAccountsClick,
            receivers = persistentListOf(),
            onReceiversClick = onReceiversClick
        )
    }
}
