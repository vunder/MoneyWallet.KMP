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
import java.math.BigDecimal

@Composable
fun BudgetEditScreen(
    viewModel: BudgetEditViewModel,
    onLimitRequest: (BigDecimal) -> Unit,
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

        BudgetEditContent(
            modifier = Modifier.padding(contentPadding),
            name = name,
            onNameChanged = { name = it },
            type = type,
            onTypeChanged = { type = it },
            limit = limit,
            onLimitClick = { onLimitRequest(viewModel.getLimit()) },
            categories = persistentListOf(),
            onCategoriesClick = { /*TODO*/ },
            dateRange = "",
            onDateRangeClick = { /*TODO*/ },
            projects = persistentListOf(),
            onProjectsClick = { /*TODO*/ },
            accounts = persistentListOf(),
            onAccountsClick = { /*TODO*/ },
            receivers = persistentListOf(),
            onReceiversClick = {}
        )
    }
}
