package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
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
fun ReportSettingsScreen(viewModel: CustomReportViewModel, database: MoneyWalletDatabase) {
    val reportSettings = remember { viewModel.getReportSettings() }
    var currentSettings by remember { mutableStateOf(ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Dates) }
    val configuration = viewModel.configuration

    var openDatesDialog by remember { mutableStateOf(false) }
    var openAccountsDialog by remember { mutableStateOf(false) }
    var openCategoriesDialog by remember { mutableStateOf(false) }
    var openProjectsDialog by remember { mutableStateOf(false) }
    var openReceiversDialog by remember { mutableStateOf(false) }
    var openConfirmStatusDialog by remember { mutableStateOf(false) }
    var openCurrencyDialog by remember { mutableStateOf(false) }
    var openReportFrequencyDialog by remember { mutableStateOf(false) }
    var openSplitCategoriesDialog by remember { mutableStateOf(false) }
    var openIncludeSubcategoriesDialog by remember { mutableStateOf(false) }
    var openSplitProjectsDialog by remember { mutableStateOf(false) }
    var openTagsSelectDialog by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(count = reportSettings.size) { index ->
            ReportSettingsItem(viewModel, reportSettings[index], database) { clickedSettings ->
                currentSettings = clickedSettings

                when (clickedSettings) {
                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Dates -> openDatesDialog =
                        true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Accounts, ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.SeveralAccounts ->
                        openAccountsDialog = true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Categories, ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.IncomeCategories, ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.ExpenseCategories, ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.SeveralCategories ->
                        openCategoriesDialog = true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Projects, ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.AtLeastOneProject ->
                        openProjectsDialog = true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Receivers, ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.AtLeastOneReceiver ->
                        openReceiversDialog = true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.TransactionConfirmStatus -> openConfirmStatusDialog =
                        true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.ReportCurrency -> openCurrencyDialog =
                        true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.ReportFrequency -> openReportFrequencyDialog =
                        true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.SplitCategories -> openSplitCategoriesDialog =
                        true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.IncludeSubcategories -> openIncludeSubcategoriesDialog =
                        true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.SplitProjects -> openSplitProjectsDialog =
                        true

                    ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Tags, ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.AtLeastOneTag ->
                        openTagsSelectDialog = true

                    else -> {}
                }
            }
        }
    }

    if (openDatesDialog) {
        val dates = arrayOf<Date?>(Date(), Date())
        viewModel.getDates(dates)
        DatesSelectDialog(
            dateRange = viewModel.dateRange,
            startDate = dates[0]!!.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
            endDate = dates[1]!!.toInstant().atZone(ZoneId.systemDefault()).toLocalDate(),
            onDismiss = { openDatesDialog = false },
            onConfirm = { (range, startDate, endDate) ->
                openDatesDialog = false
                viewModel.dateRange = range
                if (range == ReportDateRange.Custom) {
                    viewModel.configuration.setDates(
                        arrayOf(
                            startDate.toDateWithoutTime(),
                            endDate.toDateAtEndOfDay()
                        )
                    )
                }
//                        refresh(ReportSettings.TransactionConfirmStatus)
            }
        )
    }

    if (openAccountsDialog) {
        val accounts by database.accountRepo.all.collectAsStateWithLifecycle(initialValue = emptyList())

        AccountSelectDialog(
            allAccounts = accounts,
            selectedIds = remember { viewModel.configuration.accounts },
            currentSettings,
            onDismiss = { openAccountsDialog = false },
            onConfirm = { value ->
                openAccountsDialog = false
                configuration.accounts = value
//                        refresh(ReportSettings.TransactionConfirmStatus)
            }
        )
    }

    if (openCategoriesDialog) {
        val categories by database.categoryDao.getStructured("")
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val items = categories.filter {
            currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Categories
                    || currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.SeveralCategories
                    || currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.IncomeCategories && it.isIncome
                    || currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.ExpenseCategories && !it.isIncome
        }
        val canHasEmptyCategory =
            currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Categories
        var selected = remember { configuration.categories }
        if (selected == null && currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.SeveralCategories) {
            //Getting top 5 most frequently used categories for Dynamics in Categories report
            val topCategories = database.categoryDao.getTopFrequentCategories(5)
            if (topCategories.isNotEmpty()) {
                selected = topCategories.map { it.id }
            }
        }

        CategoriesSelectDialog(
            title = getSettingsName(settings = currentSettings),
            categories = items,
            selected = selected,
            canHasEmptyCategory = canHasEmptyCategory,
            includeEmptyCategory = remember { configuration.considerEmptyCategory() },
            onDismiss = { openCategoriesDialog = false },
            onConfirm = { value ->
                openCategoriesDialog = false
                configuration.categories = value.first
                if (canHasEmptyCategory)
                    configuration.setConsiderEmptyCategory(value.second)
            }
        )
    }

    if (openProjectsDialog) {
        val projects by database.projectDao.getStructured("")
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val canHasEmptyProject =
            currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Projects

        ProjectsSelectDialog(
            title = getSettingsName(settings = currentSettings),
            projects = projects,
            selected = remember { configuration.projects },
            canHasEmptyProject = canHasEmptyProject,
            includeEmptyProject = remember { configuration.considerEmptyProject() },
            onDismiss = { openProjectsDialog = false },
            onConfirm = { value ->
                openProjectsDialog = false
                configuration.projects = value.first
                if (canHasEmptyProject)
                    configuration.setConsiderEmptyProject(value.second)
            }
        )
    }

    if (openReceiversDialog) {
        val receivers by database.receiverDao.all.collectAsStateWithLifecycle(initialValue = emptyList())
        val canHasEmptyReceiver =
            currentSettings == ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.Receivers

        ReceiversSelectDialog(
            title = getSettingsName(settings = currentSettings),
            receivers = receivers,
            selected = remember { configuration.receivers },
            canHasEmptyReceiver = canHasEmptyReceiver,
            includeEmptyReceiver = remember { configuration.considerEmptyReceiver() },
            onDismiss = { openReceiversDialog = false },
            onConfirm = { value ->
                openReceiversDialog = false
                configuration.receivers = value.first
                if (canHasEmptyReceiver)
                    configuration.setConsiderEmptyReceiver(value.second)
//                    refresh(ReportSettings.TransactionConfirmStatus)
            }
        )
    }

    if (openConfirmStatusDialog) {
        ConfirmStatusSelectDialog(configuration.confirmation()) { value ->
            openConfirmStatusDialog = false
            if (value != null) {
                configuration.setConfirmStatus(value)
//                refresh(ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.TransactionConfirmStatus)
            }
        }
    }

    if (openCurrencyDialog) {
        val currencies by database.currencyRepo.observeAll.collectAsStateWithLifecycle(
            initialValue = emptyList()
        )
        val mainCurrency by database.currencyRepo.mainCurrency.collectAsStateWithLifecycle(
            initialValue = Currency.UNKNOWN
        )
        val currencyId = if (configuration.currencyId.isEmpty())
            mainCurrency.id
        else
            configuration.currencyId
        CurrencySelectDialog(currencies, currencyId) { currency ->
            openCurrencyDialog = false
            if (currency != null) {
                configuration.currencyId = currency.id
//                refresh(ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings.ReportCurrency)
            }
        }
    }

    if (openReportFrequencyDialog) {
        ReportFrequencySelectDialog(
            viewModel.frequency,
            viewModel.customYearDate,
            onDismiss = { openReportFrequencyDialog = false },
            onConfirm = { value, date ->
                openReportFrequencyDialog = false
                configuration.setReportFrequency(value)
                if (value == ReportFrequency.CustomYear)
                    viewModel.customYearDate = date
            }
        )
    }

    if (openSplitCategoriesDialog) {
        SplitCategoriesSelectDialog(configuration.splitCategories()) { value ->
            openSplitCategoriesDialog = false
            if (value != null) {
                configuration.setSplitCategories(value)
//                    refresh(ReportSettings.SplitProjects)
            }
        }
    }

    if (openIncludeSubcategoriesDialog) {
        IncludeSubcategoriesSelectDialog(configuration.includeSubcategories()) { value ->
            openIncludeSubcategoriesDialog = false
            if (value != null) {
                configuration.setIncludeSubcategories(value)
//                    refresh(ReportSettings.SplitProjects)
            }
        }
    }

    if (openSplitProjectsDialog) {
        SplitProjectsSelectDialog(configuration.splitProjects()) { value ->
            openSplitProjectsDialog = false
            if (value != null) {
                configuration.setSplitProjects(value)
//                    refresh(ReportSettings.SplitProjects)
            }
        }
    }

    if (openTagsSelectDialog) {
        val tags by database.tagDao.allFlow()
            .collectAsStateWithLifecycle(initialValue = emptyList())

        TagsSelectionDialog(
            allItems = tags,
            selected = viewModel.configuration.tags,
            hasNoTagsOption = currentSettings == ReportSettings.Tags,
            allowNullTags = configuration.withoutTags(),
            onDismiss = { openTagsSelectDialog = false },
            onConfirm = {
                openTagsSelectDialog = false
                configuration.tags = it.first
                if (currentSettings == ReportSettings.Tags)
                    configuration.setWithoutTags(it.second)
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
