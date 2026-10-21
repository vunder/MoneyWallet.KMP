package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_save_24
import moneywallet.composeapp.generated.resources.budget_create_title
import moneywallet.composeapp.generated.resources.budget_edit_title
import moneywallet.composeapp.generated.resources.budget_projects_empty
import moneywallet.composeapp.generated.resources.budget_receivers_empty
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetEditViewModel
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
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
                title = {
                    Text(
                        text = stringResource(
                            if (isNewBudget)
                                Res.string.budget_create_title
                            else
                                Res.string.budget_edit_title
                        )
                    )
                },
                navigationIcon = { BackNavigationButton(onClick = onGoBack) }
            )
        },
        floatingActionButton = {
            BudgetSaveErrorSnack(viewModel.saveError)

            FloatingActionButton(onClick = {
                viewModel.save(onGoBack)
            }) {
                Icon(painterResource(Res.drawable.baseline_save_24), null)
            }
        }
    ) { contentPadding ->
        val name by viewModel.name.collectAsState()
        val type by viewModel.type.collectAsState(initial = BudgetType.Monthly)
        val limit by viewModel.limitText.collectAsState()
        val categories by viewModel.categoriesText.collectAsState()
        val dateRange by viewModel.dateRangeText.collectAsState("")
        val projects by viewModel.projectsText.collectAsState()
        val emptyProjectsResource = stringResource(Res.string.budget_projects_empty)
        val projectsText = remember(projects) {
            projects.replace(
                "<NULL_PROJECT>",
                emptyProjectsResource
            )
        }
        val accounts by viewModel.accountsText.collectAsState()
        val receivers by viewModel.receiversText.collectAsState()
        val emptyReceiverResource = stringResource(Res.string.budget_receivers_empty)
        val receiversText = remember(receivers) {
            receivers.replace(
                "<NULL_RECEIVER>",
                emptyReceiverResource
            )
        }
        val tags by viewModel.tags.collectAsState(initial = persistentListOf())
        val allTags by viewModel.allTags.collectAsState(initial = persistentListOf())
        val isNewBudget by viewModel.isNewBudget.collectAsState()
        val periodStart by viewModel.periodStart.collectAsState()
        val periodEnd by viewModel.periodEnd.collectAsState()

        BudgetEditContent(
            modifier = Modifier
                .padding(contentPadding)
                .padding(16.dp),
            name = name,
            onNameChanged = viewModel::setName,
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
            onRemoveTag = viewModel::removeTag,
            isTypeEditable = isNewBudget,
            periodStart = periodStart,
            periodEnd = periodEnd,
            onPeriodStartChanged = viewModel::setPeriodStart,
            onPeriodEndChanged = viewModel::setPeriodEnd
        )
    }
}
