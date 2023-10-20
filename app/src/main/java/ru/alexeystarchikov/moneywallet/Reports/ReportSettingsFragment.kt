package ru.alexeystarchikov.moneywallet.Reports

import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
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
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.dialogs.NewCustomReportDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.Reports.settings.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.CategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.ConfirmStatusSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.CurrencySelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.DatesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.IncludeSubcategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.ProjectsSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.ReceiversSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.ReportFrequencySelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.SplitCategoriesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.SplitProjectsSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.TagsSelectionDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportAccountsSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportAtLeastOneProjectSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportAtLeastOneReceiverSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportAtLeastOneTagSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportConfirmStatusSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportCurrencySettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportDatesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportExpenseCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportFrequencySettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportIncludeSubcategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportIncomeCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportProjectsSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportReceiversSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportSeveralCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportSplitCategoriesSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportSplitProjectsSettingsValue
import ru.alexeystarchikov.moneywallet.Reports.settings.getReportTagsSettingsValue
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.Date
import javax.inject.Inject

@AndroidEntryPoint
class ReportSettingsFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var viewModel: CustomReportViewModel? = null
    private var optionsMenu: Menu? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            arguments?.getSerializable("presenter", ReportPresenter::class.java)
        else
            arguments?.getSerializable("presenter") as? ReportPresenter
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
        }
    }

    @Composable
    override fun ComposableContent() {
        val reportSettings = remember { viewModel!!.getReportSettings() }
        var currentSettings by remember { mutableStateOf(ReportSettings.Dates) }
        val configuration = viewModel!!.configuration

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
                ReportSettingsItem(reportSettings[index]) { clickedSettings ->
                    currentSettings = clickedSettings

                    when (clickedSettings) {
                        ReportSettings.Dates -> openDatesDialog = true
                        ReportSettings.Accounts, ReportSettings.SeveralAccounts ->
                            openAccountsDialog = true

                        ReportSettings.Categories, ReportSettings.IncomeCategories, ReportSettings.ExpenseCategories, ReportSettings.SeveralCategories ->
                            openCategoriesDialog = true

                        ReportSettings.Projects, ReportSettings.AtLeastOneProject ->
                            openProjectsDialog = true

                        ReportSettings.Receivers, ReportSettings.AtLeastOneReceiver ->
                            openReceiversDialog = true

                        ReportSettings.TransactionConfirmStatus -> openConfirmStatusDialog = true
                        ReportSettings.ReportCurrency -> openCurrencyDialog = true
                        ReportSettings.ReportFrequency -> openReportFrequencyDialog = true
                        ReportSettings.SplitCategories -> openSplitCategoriesDialog = true
                        ReportSettings.IncludeSubcategories -> openIncludeSubcategoriesDialog = true
                        ReportSettings.SplitProjects -> openSplitProjectsDialog = true
                        ReportSettings.Tags, ReportSettings.AtLeastOneTag ->
                            openTagsSelectDialog = true

                        else -> {}
                    }
                }
            }
        }

        if (openDatesDialog) {
            val dates = arrayOf<Date?>(Date(), Date())
            viewModel!!.getDates(dates)
            DatesSelectDialog(
                dateRange = viewModel!!.dateRange,
                startDate = dates[0]!!,
                endDate = dates[1]!!,
                onDismiss = { openDatesDialog = false },
                onConfirm = { (range, startDate, endDate) ->
                    openDatesDialog = false
                    viewModel?.dateRange = range
                    if (range == ReportDateRange.Custom) {
                        viewModel?.configuration?.setDates(arrayOf(startDate, endDate))
                    }
//                        refresh(ReportSettings.TransactionConfirmStatus)
                }
            )
        }

        if (openAccountsDialog) {
            val accounts by database.accountRepo.all.collectAsStateWithLifecycle(initialValue = emptyList())

            AccountSelectDialog(
                allAccounts = accounts,
                selectedIds = remember { viewModel!!.configuration.accounts },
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
                currentSettings == ReportSettings.Categories
                        || currentSettings == ReportSettings.SeveralCategories
                        || currentSettings == ReportSettings.IncomeCategories && it.isIncome
                        || currentSettings == ReportSettings.ExpenseCategories && !it.isIncome
            }
            val canHasEmptyCategory = currentSettings == ReportSettings.Categories
            var selected = remember { configuration.categories }
            if (selected == null && currentSettings == ReportSettings.SeveralCategories) {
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
            val canHasEmptyProject = currentSettings == ReportSettings.Projects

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
            val canHasEmptyReceiver = currentSettings == ReportSettings.Receivers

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
                    refresh(ReportSettings.TransactionConfirmStatus)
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
                    refresh(ReportSettings.ReportCurrency)
                }
            }
        }

        if (openReportFrequencyDialog) {
            ReportFrequencySelectDialog(viewModel!!.frequency) { value ->
                openReportFrequencyDialog = false
                if (value != null) {
                    configuration.setReportFrequency(value)
                    refresh(ReportSettings.ReportFrequency)
                }
            }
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
                selected = viewModel!!.configuration.tags,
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
    fun ReportSettingsItem(settings: ReportSettings, onClick: (ReportSettings) -> Unit) {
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
                    configuration = viewModel!!.configuration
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }


    @Composable
    fun getSettingsValue(settings: ReportSettings, configuration: ReportConfiguration): String {
        return when (settings) {
            ReportSettings.Dates -> getReportDatesSettingsValue(
                viewModel!!.dateRange,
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

            ReportSettings.ReportFrequency -> getReportFrequencySettingsValue(viewModel!!.frequency)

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

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_report_settings, menu)
        optionsMenu = menu
        updateMenu()
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.save_new_report -> {
                lifecycleScope.launch {
                    val presenter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                        arguments?.getSerializable("presenter", ReportPresenter::class.java)
                    else
                        arguments?.getSerializable("presenter") as? ReportPresenter
                    NewCustomReportDialogFragment.createCustomReport(
                        presenter!!,
                        requireActivity().supportFragmentManager
                    )
                        .collect {
                            viewModel?.saveNewReport(requireActivity(), it)
                            ViewModelProvider(
                                requireActivity(),
                                viewModelFactory
                            )[ReportsViewModel::class.java].addCustomReport(
                                viewModel!!.presenter!!,
                                requireContext()
                            )
                            updateMenu()
                        }
                }
                return true
            }

            R.id.replace_existing_report -> {
                viewModel!!.saveCurrentConfiguration(requireContext())
                updateMenu()
                return true
            }
        }
        return false
    }

    private fun updateMenu() {
        optionsMenu?.findItem(R.id.save_new_report)?.isEnabled = viewModel!!.configuration.changed()
        optionsMenu?.findItem(R.id.replace_existing_report)?.isEnabled =
            viewModel!!.configuration.changed()
    }

    private fun refresh(settingsItem: ReportSettings) {
//        val settings = viewModel!!.getReportSettings()
//        val index = settings.indexOfFirst { it == settingsItem }
//        if (index >= 0)
//            _binding?.reportSettingsRecyclerView?.adapter?.notifyItemChanged(index)
        updateMenu()
    }

    companion object {
        fun newInstance(presenter: ReportPresenter): ReportSettingsFragment =
            ReportSettingsFragment().apply {
                arguments = bundleOf("presenter" to presenter)
            }
    }
}
