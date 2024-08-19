package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.CategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.ConfirmStatusSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.CurrencySelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.DatesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.IncludeSubcategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.ProjectsSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.ReceiversSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.ReportFrequencySelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.SplitCategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.SplitProjectsSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.TagsSelectionDialog
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportAccountsSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportAtLeastOneProjectSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportAtLeastOneReceiverSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportAtLeastOneTagSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportConfirmStatusSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportCurrencySettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportDatesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportExpenseCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportFrequencySettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportIncludeSubcategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportIncomeCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportProjectsSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportReceiversSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportSeveralCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportSplitCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportSplitProjectsSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.presentation.settings.getReportTagsSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateAtEndOfDay
import ru.alexeystarchikov.moneywallet.Reports.useCases.toDateWithoutTime
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import java.time.ZoneId
import java.util.Date

@Composable
fun ReportSettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: ReportSettingsViewModel
) {
    val reportSettings by viewModel.settings.collectAsState()
    var currentSettings by remember { mutableStateOf(ReportSettings.Dates) }

    var openDatesDialog by remember { mutableStateOf(false) }
    var openAccountsDialog by remember { mutableStateOf(false) }
    var openCategoriesDialog by remember { mutableStateOf(false) }
    var openSeveralCategoriesDialog by remember { mutableStateOf(false) }
    var openProjectsDialog by remember { mutableStateOf(false) }
    var openReceiversDialog by remember { mutableStateOf(false) }
    var openConfirmStatusDialog by remember { mutableStateOf(false) }
    var openCurrencyDialog by remember { mutableStateOf(false) }
    var openReportFrequencyDialog by remember { mutableStateOf(false) }
    var openSplitCategoriesDialog by remember { mutableStateOf(false) }
    var openIncludeSubcategoriesDialog by remember { mutableStateOf(false) }
    var openSplitProjectsDialog by remember { mutableStateOf(false) }
    var openTagsSelectDialog by remember { mutableStateOf(false) }

//    LazyColumn(modifier = modifier) {
//        items(items = reportSettings) { item ->
//            ReportSettingsItem(
//                viewModel,
//                item,
//                viewModel.database
//            ) { clickedSettings ->
//                currentSettings = clickedSettings
//
//                when (clickedSettings) {
//                    ReportSettings.Dates -> openDatesDialog =
//                        true
//
//                    ReportSettings.Accounts, ReportSettings.SeveralAccounts ->
//                        openAccountsDialog = true
//
//                    ReportSettings.Categories, ReportSettings.IncomeCategories, ReportSettings.ExpenseCategories ->
//                        openCategoriesDialog = true
//
//                    ReportSettings.SeveralCategories ->
//                        openSeveralCategoriesDialog = true
//
//                    ReportSettings.Projects, ReportSettings.AtLeastOneProject ->
//                        openProjectsDialog = true
//
//                    ReportSettings.Receivers, ReportSettings.AtLeastOneReceiver ->
//                        openReceiversDialog = true
//
//                    ReportSettings.TransactionConfirmStatus -> openConfirmStatusDialog =
//                        true
//
//                    ReportSettings.ReportCurrency -> openCurrencyDialog =
//                        true
//
//                    ReportSettings.ReportFrequency -> openReportFrequencyDialog =
//                        true
//
//                    ReportSettings.SplitCategories -> openSplitCategoriesDialog =
//                        true
//
//                    ReportSettings.IncludeSubcategories -> openIncludeSubcategoriesDialog =
//                        true
//
//                    ReportSettings.SplitProjects -> openSplitProjectsDialog =
//                        true
//
//                    ReportSettings.Tags, ReportSettings.AtLeastOneTag ->
//                        openTagsSelectDialog = true
//
//                    else -> {}
//                }
//            }
//        }
//    }

    if (openDatesDialog) {
        val dates by viewModel.dates.collectAsState()
        val dateRange by viewModel.dateRange.collectAsState()
        DatesSelectDialog(
            dateRange = dateRange,
            startDate = dates[0].toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
            endDate = dates[1].toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
            onDismiss = { openDatesDialog = false },
            onConfirm = { (range, startDate, endDate) ->
                openDatesDialog = false
                viewModel.setDateRange(range)
                if (range == ReportDateRange.Custom) {
                    viewModel.setDates(
                        arrayOf(
                            startDate.toDateWithoutTime(),
                            endDate.toDateAtEndOfDay()
                        )
                    )
                }
            }
        )
    }

    if (openAccountsDialog) {
        val allAccounts by viewModel.allAccounts.collectAsState(initial = emptyList())
        val selectedAccounts by viewModel.selectedAccounts.collectAsState(initial = null)

        AccountSelectDialog(
            allAccounts = allAccounts,
            selectedIds = selectedAccounts,
            currentSettings,
            onDismiss = { openAccountsDialog = false },
            onConfirm = { value ->
                openAccountsDialog = false
                viewModel.setAccounts(value)
//                        refresh(ReportSettings.TransactionConfirmStatus)
            }
        )
    }

    if (openCategoriesDialog) {
        val categories by viewModel.allCategories.collectAsState(initial = emptyList())
        val items = categories.filter {
            currentSettings == ReportSettings.Categories
                    || currentSettings == ReportSettings.IncomeCategories && it.isIncome
                    || currentSettings == ReportSettings.ExpenseCategories && !it.isIncome
        }
        val canHasEmptyCategory = currentSettings == ReportSettings.Categories
        val selected by viewModel.categories.collectAsState(initial = null)
        val considerEmptyCategory by viewModel.considerEmptyCategory.collectAsState(initial = false)

        CategoriesSelectDialog(
            title = getSettingsName(settings = currentSettings),
            categories = items,
            selected = selected,
            canHasEmptyCategory = canHasEmptyCategory,
            includeEmptyCategory = considerEmptyCategory,
            onDismiss = { openCategoriesDialog = false },
            onConfirm = { value ->
                openCategoriesDialog = false
                viewModel.setCategories(value.first)
                if (canHasEmptyCategory)
                    viewModel.setConsiderEmptyCategory(value.second)
            }
        )
    }

    if (openSeveralCategoriesDialog) {
        val categories by viewModel.allCategories.collectAsState(initial = emptyList())
        val selected by viewModel.severalCategories.collectAsState(initial = emptyList())

        CategoriesSelectDialog(
            title = getSettingsName(settings = currentSettings),
            categories = categories,
            selected = selected,
            canHasEmptyCategory = false,
            includeEmptyCategory = false,
            onDismiss = { openSeveralCategoriesDialog = false },
            onConfirm = { value ->
                openSeveralCategoriesDialog = false
                viewModel.setCategories(value.first)
            }
        )
    }

    if (openProjectsDialog) {
        val projects by viewModel.allProjects.collectAsState(initial = emptyList())
        val canHasEmptyProject =
            currentSettings == ReportSettings.Projects
        val selectedProjects by viewModel.projects.collectAsState(initial = null)
        val considerEmptyProject by viewModel.considerEmptyProject.collectAsState(initial = false)

        ProjectsSelectDialog(
            title = getSettingsName(settings = currentSettings),
            projects = projects,
            selected = selectedProjects,
            canHasEmptyProject = canHasEmptyProject,
            includeEmptyProject = considerEmptyProject,
            onDismiss = { openProjectsDialog = false },
            onConfirm = { value ->
                openProjectsDialog = false
                viewModel.setProjects(value.first)
                if (canHasEmptyProject)
                    viewModel.setConsiderEmptyProject(value.second)
            }
        )
    }

    if (openReceiversDialog) {
        val receivers by viewModel.allReceivers.collectAsState(initial = emptyList())
        val canHasEmptyReceiver =
            currentSettings == ReportSettings.Receivers
        val selectedReceivers by viewModel.receivers.collectAsState(initial = null)
        val considerEmptyReceiver by viewModel.considerEmptyReceiver.collectAsState(initial = false)

        ReceiversSelectDialog(
            title = getSettingsName(settings = currentSettings),
            receivers = receivers,
            selected = selectedReceivers,
            canHasEmptyReceiver = canHasEmptyReceiver,
            includeEmptyReceiver = considerEmptyReceiver,
            onDismiss = { openReceiversDialog = false },
            onConfirm = { value ->
                openReceiversDialog = false
                viewModel.setReceivers(value.first)
                if (canHasEmptyReceiver)
                    viewModel.setConsiderEmptyReceiver(value.second)
//                    refresh(ReportSettings.TransactionConfirmStatus)
            }
        )
    }

    if (openConfirmStatusDialog) {
        val confirmationStatus by viewModel.confirmationStatus.collectAsState(initial = ConfirmStatus.AnyTransaction)
        ConfirmStatusSelectDialog(confirmationStatus) { value ->
            openConfirmStatusDialog = false
            if (value != null) {
                viewModel.setConfirmationStatus(value)
//                refresh(ReportSettings.TransactionConfirmStatus)
            }
        }
    }

    if (openCurrencyDialog) {
        val currencies by viewModel.allCurrencies.collectAsState(initial = emptyList())
        val currency by viewModel.currency.collectAsState(initial = Currency.UNKNOWN)
        CurrencySelectDialog(currencies, currency!!.id) { choice ->
            openCurrencyDialog = false
            if (choice != null) {
                viewModel.setCurrencyId(choice.id)
//                refreshReportSettings.ReportCurrency)
            }
        }
    }

    if (openReportFrequencyDialog) {
        val frequency by viewModel.frequency.collectAsState()
        val customYearDate by viewModel.customYearDate.collectAsState()

        ReportFrequencySelectDialog(
            frequency,
            customYearDate,
            onDismiss = { openReportFrequencyDialog = false },
            onConfirm = { value, date ->
                openReportFrequencyDialog = false
                viewModel.setReportFrequency(value)
                if (value == ReportFrequency.CustomYear)
                    viewModel.setCustomYearDate(date)
            }
        )
    }

    if (openSplitCategoriesDialog) {
        val splitCategories by viewModel.splitCategories.collectAsState(initial = false)

        SplitCategoriesSelectDialog(splitCategories) { value ->
            openSplitCategoriesDialog = false
            if (value != null) {
                viewModel.setSplitCategories(value)
//                    refresh(ReportSettings.SplitProjects)
            }
        }
    }

    if (openIncludeSubcategoriesDialog) {
        val includeSubcategories by viewModel.includeSubcategories.collectAsState(initial = false)

        IncludeSubcategoriesSelectDialog(includeSubcategories) { value ->
            openIncludeSubcategoriesDialog = false
            if (value != null) {
                viewModel.setIncludeSubcategories(value)
//                    refresh(ReportSettings.SplitProjects)
            }
        }
    }

    if (openSplitProjectsDialog) {
        val splitProjects by viewModel.splitProjects.collectAsState(initial = false)

        SplitProjectsSelectDialog(splitProjects) { value ->
            openSplitProjectsDialog = false
            if (value != null) {
                viewModel.setSplitProjects(value)
//                    refresh(ReportSettings.SplitProjects)
            }
        }
    }

    if (openTagsSelectDialog) {
        val tags by viewModel.allTags.collectAsState(initial = emptyList())
        val selectedTags by viewModel.tags.collectAsState(initial = null)
        val withoutTags by viewModel.withoutTags.collectAsState(initial = false)

        TagsSelectionDialog(
            allItems = tags,
            selected = selectedTags,
            hasNoTagsOption = currentSettings == ReportSettings.Tags,
            allowNullTags = withoutTags,
            onDismiss = { openTagsSelectDialog = false },
            onConfirm = {
                openTagsSelectDialog = false
                viewModel.setTags(it.first)
                if (currentSettings == ReportSettings.Tags)
                    viewModel.setWithoutTags(it.second)
            }
        )
    }
}

@Composable
fun ReportSettingsItem(
    viewModel: CustomReportViewModel,
    settings: ReportSettings,
    database: MoneyWalletDatabase,
    onClick: (ReportSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(settings) }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface,
            text = getSettingsName(settings = settings)
        )
        Text(
            fontSize = 16.sp,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurface,
            text = getSettingsValue(
                settings = settings,
                configuration = viewModel.configuration,
                database = database,
                viewModel = viewModel
            )
        )
    }
}

@Composable
private fun getSettingsName(settings: ReportSettings) =
    stringResource(
        id = when (settings) {
            ReportSettings.Dates -> R.string.report_settings_dates
            ReportSettings.Accounts, ReportSettings.SeveralAccounts -> R.string.report_settings_accounts
            ReportSettings.Categories -> R.string.report_settings_categories
            ReportSettings.Projects -> R.string.report_settings_projects
            ReportSettings.Receivers -> R.string.report_settings_receivers
            ReportSettings.AtLeastOneProject -> R.string.report_settings_at_least_one_project
            ReportSettings.IncomeCategories -> R.string.report_settings_income_categories
            ReportSettings.ExpenseCategories -> R.string.report_settings_expense_categories
            ReportSettings.TransactionConfirmStatus -> R.string.report_settings_transaction_confirmation_status
            ReportSettings.ReportCurrency -> R.string.report_settings_report_currency
            ReportSettings.ReportFrequency -> R.string.report_settings_report_frequency
            ReportSettings.AtLeastOneReceiver -> R.string.report_settings_at_least_one_receiver
            ReportSettings.SplitCategories -> R.string.report_settings_split_categories
            ReportSettings.SeveralCategories -> R.string.report_settings_several_categories
            ReportSettings.IncludeSubcategories -> R.string.report_settings_include_subcategories
            ReportSettings.SplitProjects -> R.string.report_settings_split_projects
            ReportSettings.Tags, ReportSettings.AtLeastOneTag -> R.string.report_settings_tags
            else -> R.string.report_settings_unknown
        }
    )

@Composable
fun getSettingsValue(
    viewModel: CustomReportViewModel,
    settings: ReportSettings,
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    return when (settings) {
        ReportSettings.Dates -> getReportDatesSettingsValue(
            viewModel.dateRange,
            configuration
        )

        ReportSettings.Accounts, ReportSettings.SeveralAccounts -> getReportAccountsSettingsValue(
            settings,
            configuration,
            database
        )

        ReportSettings.Categories -> getReportCategoriesSettingsValue(configuration, database)

        ReportSettings.Projects -> getReportProjectsSettingsValue(configuration, database)

        ReportSettings.Receivers -> getReportReceiversSettingsValue(configuration, database)

        ReportSettings.AtLeastOneProject -> getReportAtLeastOneProjectSettingsValue(
            configuration,
            database
        )

        ReportSettings.IncomeCategories -> getReportIncomeCategoriesSettingsValue(
            configuration,
            database
        )

        ReportSettings.ExpenseCategories -> getReportExpenseCategoriesSettingsValue(
            configuration,
            database
        )

        ReportSettings.TransactionConfirmStatus -> getReportConfirmStatusSettingsValue(
            configuration.confirmation()
        )

        ReportSettings.ReportCurrency -> getReportCurrencySettingsValue(
            configuration.currencyId,
            database
        )

        ReportSettings.ReportFrequency -> getReportFrequencySettingsValue(viewModel.frequency)

        ReportSettings.AtLeastOneReceiver -> getReportAtLeastOneReceiverSettingsValue(
            configuration,
            database
        )

        ReportSettings.SplitCategories -> getReportSplitCategoriesSettingsValue(configuration.splitCategories())

        ReportSettings.SeveralCategories -> getReportSeveralCategoriesSettingsValue(
            configuration,
            database
        )

        ReportSettings.IncludeSubcategories -> getReportIncludeSubcategoriesSettingsValue(
            configuration.includeSubcategories()
        )

        ReportSettings.SplitProjects -> getReportSplitProjectsSettingsValue(configuration.splitProjects())

        ReportSettings.Tags -> getReportTagsSettingsValue(configuration, database)

        ReportSettings.AtLeastOneTag -> getReportAtLeastOneTagSettingsValue(
            configuration,
            database
        )

        else -> "<$settings>"
    }
}
