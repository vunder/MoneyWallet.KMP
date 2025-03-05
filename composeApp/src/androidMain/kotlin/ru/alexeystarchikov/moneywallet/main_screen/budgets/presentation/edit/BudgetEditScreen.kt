package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class)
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
    val snackbarHostState = LocalSnackbarHostState.current

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val isNewBudget by viewModel.isNewBudget.collectAsState()
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = if (isNewBudget) R.string.budget_create_title else R.string.budget_edit_title)) },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            val localContext = LocalContext.current
            val coroutineScope = rememberCoroutineScope()

            FloatingActionButton(onClick = {
                if (viewModel.name.isEmpty())
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(localContext.getString(R.string.budget_name_empty))
                    }
                else if (viewModel.isCategoriesEmpty())
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(localContext.getString(R.string.budget_categories_empty_message))
                    }
                else {
                    viewModel.save()
                    onGoBack()
                }
            }) {
                Icon(Icons.Default.Save, null)
            }
        }
    ) { contentPadding ->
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
        val tags by viewModel.tags.collectAsState(initial = persistentListOf())
        val allTags by viewModel.allTags.collectAsState(initial = persistentListOf())

        BudgetEditContent(
            modifier = Modifier
                .padding(contentPadding)
                .padding(16.dp),
            name = viewModel.name,
            onNameChanged = { viewModel.name = it },
            type = type,
            onTypeChanged = viewModel::setType,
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
            onReceiversClick = onReceiversClick,
            tags = tags,
            allTags = allTags,
            onAddTag = viewModel::addTag,
            onRemoveTag = viewModel::removeTag
        )
    }
}
