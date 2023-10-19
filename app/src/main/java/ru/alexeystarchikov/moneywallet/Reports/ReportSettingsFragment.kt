package ru.alexeystarchikov.moneywallet.Reports

import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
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
import ru.alexeystarchikov.moneywallet.Reports.dialogs.CategoriesSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.dialogs.NewCustomReportDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.dialogs.ProjectsSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.dialogs.ReceiversSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.dialogs.TagsSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.Reports.settings.AccountSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.ConfirmStatusSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.CurrencySelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.DatesSelectDialog
import ru.alexeystarchikov.moneywallet.Reports.settings.ReportFrequencySelectDialog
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
        var openConfirmStatusDialog by remember { mutableStateOf(false) }
        var openCurrencyDialog by remember { mutableStateOf(false) }
        var openReportFrequencyDialog by remember { mutableStateOf(false) }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(count = reportSettings.size) { index ->
                ReportSettingsItem(reportSettings[index]) { clickedSettings ->
                    when (clickedSettings) {
                        ReportSettings.Dates -> openDatesDialog = true
                        ReportSettings.Accounts, ReportSettings.SeveralAccounts -> {
                            currentSettings = clickedSettings
                            openAccountsDialog = true
                        }

                        ReportSettings.TransactionConfirmStatus -> openConfirmStatusDialog = true
                        ReportSettings.ReportCurrency -> openCurrencyDialog = true
                        ReportSettings.ReportFrequency -> openReportFrequencyDialog = true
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

    private fun settingsItemClick(reportSettings: ReportSettings, title: String) {
        val configuration = viewModel!!.configuration
        when (reportSettings) {
            ReportSettings.Categories, ReportSettings.IncomeCategories, ReportSettings.ExpenseCategories, ReportSettings.SeveralCategories -> lifecycleScope.launch {
                CategoriesSelectionDialogFragment.select(
                    viewModel!!.presenter!!,
                    requireActivity().supportFragmentManager,
                    reportSettings,
                    /*if (reportSettings == ReportSettings.SeveralCategories) 5 else */null
                )
                    .collect { refresh(reportSettings) }
            }

            ReportSettings.Projects, ReportSettings.AtLeastOneProject -> lifecycleScope.launch {
                ProjectsSelectionDialogFragment.select(
                    viewModel!!.presenter!!,
                    requireActivity().supportFragmentManager,
                    reportSettings == ReportSettings.Projects
                )
                    .collect { refresh(reportSettings) }
            }

            ReportSettings.Receivers, ReportSettings.AtLeastOneReceiver -> lifecycleScope.launch {
                ReceiversSelectionDialogFragment.select(
                    viewModel!!.presenter!!,
                    requireActivity().supportFragmentManager,
                    reportSettings == ReportSettings.Receivers
                )
                    .collect { refresh(reportSettings) }
            }

            ReportSettings.SplitCategories -> {
                val items = arrayOf(
                    getString(R.string.report_settings_split_categories_false),
                    getString(R.string.report_settings_split_categories_true)
                )
                //Arrays.asList().toArray(new CharSequence[4]);
                AlertDialog.Builder(requireContext())
                    .setTitle(title)
                    .setSingleChoiceItems(
                        items,
                        if (configuration.splitCategories()) 1 else 0
                    ) { dialogInterface: DialogInterface, what: Int ->
                        configuration.setSplitCategories(what == 1)
                        dialogInterface.dismiss()
                        refresh(reportSettings)
                    }
                    .show()
            }

            ReportSettings.IncludeSubcategories -> {
                val items = arrayOf(
                    getString(R.string.report_settings_include_subcategories_false),
                    getString(R.string.report_settings_include_subcategories_true)
                )
                //Arrays.asList().toArray(new CharSequence[4]);
                AlertDialog.Builder(requireContext())
                    .setTitle(title)
                    .setSingleChoiceItems(
                        items,
                        if (configuration.includeSubcategories()) 1 else 0
                    ) { dialogInterface: DialogInterface, what: Int ->
                        configuration.setIncludeSubcategories(what == 1)
                        dialogInterface.dismiss()
                        refresh(reportSettings)
                    }
                    .show()
            }

            ReportSettings.SplitProjects -> {
                val items = arrayOf(
                    getString(R.string.report_settings_split_projects_false),
                    getString(R.string.report_settings_split_projects_true)
                )
                AlertDialog.Builder(requireContext())
                    .setTitle(title)
                    .setSingleChoiceItems(
                        items,
                        if (configuration.splitProjects()) 1 else 0
                    ) { dialogInterface: DialogInterface, what: Int ->
                        configuration.setSplitProjects(what == 1)
                        dialogInterface.dismiss()
                        refresh(reportSettings)
                    }
                    .show()
            }

            ReportSettings.Tags, ReportSettings.AtLeastOneTag -> lifecycleScope.launch {
                TagsSelectionDialogFragment.select(
                    viewModel!!.presenter!!,
                    requireActivity().supportFragmentManager,
                    reportSettings == ReportSettings.Tags
                )
                    .collect { refresh(reportSettings) }
            }

            else -> {
            }
        }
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
