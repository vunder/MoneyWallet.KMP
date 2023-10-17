package ru.alexeystarchikov.moneywallet.Reports

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.view.*
import android.widget.TextView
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
import androidx.compose.runtime.remember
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
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.dialogs.*
import ru.alexeystarchikov.moneywallet.Reports.models.*
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportSettingsBinding
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import java.text.DateFormat
import java.util.*
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

@AndroidEntryPoint
class ReportSettingsFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var viewModel: CustomReportViewModel? = null
    private var optionsMenu: Menu? = null
    private var _binding: FragmentReportSettingsBinding? = null
    private val binding get() = _binding!!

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

//    override fun onCreateView(
//        inflater: LayoutInflater,
//        container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        _binding = FragmentReportSettingsBinding.inflate(inflater, container, false)
//
//        val adapter = ReportSettingsAdapter(viewModel!!.getReportSettings(), ::settingsItemClick)
//        binding.reportSettingsRecyclerView.layoutManager = LinearLayoutManager(context)
//        binding.reportSettingsRecyclerView.adapter = adapter
//
//        return binding.root
//    }

    @Composable
    override fun ComposableContent() {
        val reportSettings = remember { viewModel!!.getReportSettings() }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(count = reportSettings.size) { index ->
                ReportSettingsItem(reportSettings[index])
            }
        }
    }

    @Composable
    fun ReportSettingsItem(settings: ReportSettings) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { }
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

    @Composable
    fun getSettingsValue(settings: ReportSettings, configuration: ReportConfiguration): String {
        return when (settings) {
            ReportSettings.Dates -> {
                when (val dateRange = viewModel!!.dateRange) {
                    ReportDateRange.Months1 -> stringResource(R.string.report_settings_dates_month1)
                    ReportDateRange.PrevMonth -> stringResource(R.string.report_settings_dates_prev_month)
                    ReportDateRange.Months3 -> stringResource(R.string.report_settings_dates_months3)
                    ReportDateRange.HalfYear -> stringResource(R.string.report_settings_dates_half_year)
                    ReportDateRange.Year -> stringResource(R.string.report_settings_dates_year)
                    ReportDateRange.FiscalYear -> stringResource(R.string.report_settings_dates_fiscal_year)
                    ReportDateRange.AllTheTime -> stringResource(R.string.report_settings_dates_all_the_time)
                    ReportDateRange.Custom -> {
                        val dates = arrayOfNulls<Date>(2)
                        configuration.getDateRange(dates, dateRange)
                        val dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT)
                        String.format(
                            "%s - %s",
                            dateFormat.format(dates[0]!!),
                            dateFormat.format(dates[1]!!)
                        )
                    }
                }
            }

            ReportSettings.Accounts, ReportSettings.SeveralAccounts -> {
                var accounts = configuration.accounts
                if (accounts == null && settings == ReportSettings.SeveralAccounts) {
                    val ids: MutableList<UUID> = ArrayList()
                    for ((id, _, _, _, _, isOpen) in database.accountDao.all()) {
                        if (!isOpen) continue
                        if (ids.size >= 3) break
                        ids.add(id)
                    }
                    if (ids.isNotEmpty()) {
                        accounts = ids
                    }
                }
                if (accounts == null) {
                    stringResource(
                        if (settings == ReportSettings.Accounts)
                            R.string.report_settings_accounts_all_accounts
                        else
                            R.string.report_settings_accounts_no_accounts
                    )
                } else {
                    var value =
                        accounts.map { database.accountDao[it] }.mapNotNull { it?.name }.take(3)
                            .joinToString(", ")
                    if (accounts.size > 3) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.Categories -> {
                val categories = configuration.categories
                val includeEmpty = configuration.considerEmptyCategory()
                if (categories == null) {
                    if (includeEmpty) {
                        stringResource(R.string.report_settings_categories_any_category)
                    } else {
                        stringResource(R.string.report_settings_categories_all_not_empty_category)
                    }
                } else {
                    val categoryNames = ArrayList<String>()
                    if (includeEmpty) {
                        categoryNames.add(getString(R.string.report_settings_categories_empty_category))
                    }
                    categoryNames.addAll(categories.mapNotNull { database.categoryDao[it]?.name })
                    var idx = min(3, categoryNames.size - if (includeEmpty) 1 else 0)
                    idx = max(0, idx)
                    var value = categoryNames.subList(0, idx).joinToString(", ")
                    if (categories.size > min(if (includeEmpty) 2 else 3, categories.size)) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.Projects -> {
                val projects = configuration.projects
                val includeEmpty = configuration.considerEmptyProject()
                if (projects == null) {
                    if (includeEmpty) {
                        stringResource(R.string.report_settings_projects_any_project)
                    } else {
                        stringResource(R.string.report_settings_projects_all_not_empty_project)
                    }
                } else {
                    val projectNames = ArrayList<String>()
                    if (includeEmpty) {
                        projectNames.add(getString(R.string.report_settings_projects_empty_project))
                    }
                    projectNames.addAll(projects.mapNotNull { database.projectDao[it]?.name })
                    var idx = min(3, projectNames.size - if (includeEmpty) 1 else 0)
                    idx = max(0, idx)
                    var value = projectNames.subList(0, idx).joinToString(", ")
                    if (projects.size > min(if (includeEmpty) 2 else 3, projects.size)) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.Receivers -> {
                val receivers = configuration.receivers
                val includeEmpty = configuration.considerEmptyReceiver()
                if (receivers == null) {
                    if (includeEmpty) {
                        stringResource(R.string.report_settings_receivers_any_receiver)
                    } else {
                        stringResource(R.string.report_settings_receivers_all_not_empty_receiver)
                    }
                } else {
                    val receiverNames = ArrayList<String>()
                    if (includeEmpty) {
                        receiverNames.add(getString(R.string.report_settings_receivers_empty_receiver))
                    }
                    receiverNames.addAll(receivers.mapNotNull { database.receiverDao[it]?.name })
                    var idx = min(3, receiverNames.size - if (includeEmpty) 1 else 0)
                    idx = max(0, idx)
                    var value = receiverNames.subList(0, idx).joinToString(", ")
                    if (receivers.size > min(if (includeEmpty) 2 else 3, receivers.size)) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.AtLeastOneProject -> {
                val projects = configuration.projects
                if (projects == null) {
                    stringResource(R.string.report_settings_projects_all_not_empty_project)
                } else {
                    var value =
                        projects.map { database.projectDao[it] }.mapNotNull { it?.name }.take(3)
                            .joinToString(", ")
                    if (projects.size > 3) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.IncomeCategories -> {
                val categories = configuration.categories
                if (categories == null) {
                    stringResource(R.string.report_settings_categories_all_income_categories)
                } else {
                    var value =
                        categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                            .take(3).joinToString(", ")
                    if (categories.size > 3) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.ExpenseCategories -> {
                val categories = configuration.categories
                if (categories == null) {
                    stringResource(R.string.report_settings_categories_all_expense_categories)
                } else {
                    var value =
                        categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                            .take(3).joinToString(", ")
                    if (categories.size > 3) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.TransactionConfirmStatus -> {
                when (configuration.confirmation()) {
                    ConfirmStatus.AnyTransaction -> stringResource(R.string.report_settings_transaction_confirmation_status_any_transaction)
                    ConfirmStatus.ConfirmedTransactions -> stringResource(R.string.report_settings_transaction_confirmation_status_confirmed_transactions)
                    ConfirmStatus.NotConfirmedTransactions -> stringResource(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions)
                }
            }

            ReportSettings.ReportCurrency -> {
                val currencyId = configuration.currencyId
                val currency by database.currencyRepo.byId(currencyId).collectAsStateWithLifecycle(
                    initialValue = Currency.UNKNOWN
                )
                if (currency == null) {
                    val mainCurrency by database.currencyRepo.mainCurrency.collectAsStateWithLifecycle(
                        initialValue = Currency.UNKNOWN
                    )
                    "${mainCurrency.name}, ${mainCurrency.suffix}"
                } else {
                    "${currency?.name}, ${currency?.suffix}"
                }
//                lifecycleScope.launch {
//                    if (currencyId.isEmpty() || currencyId == database.currencyRepo.mainCurrency.first().id) {
//                        stringResource(R.string.currency_maincurrency)
//                    } else {
//                        val currency = database.currencyDao[currencyId]
//                            ?: database.currencyRepo.mainCurrency.firstOrNull()
//                            ?: database.currencyRepo.observeAll.first().firstOrNull()
//                            ?: Currency.UNKNOWN
//                        String.format("%s, %s", currency.name, currency.suffix)
//                    }
//                }
            }

            ReportSettings.ReportFrequency -> {
                when (viewModel!!.frequency) {
                    ReportFrequency.Day -> stringResource(R.string.report_settings_report_frequency_day)
                    ReportFrequency.Week -> stringResource(R.string.report_settings_report_frequency_week)
                    ReportFrequency.Month -> stringResource(R.string.report_settings_report_frequency_month)
                    ReportFrequency.Year -> stringResource(R.string.report_settings_report_frequency_year)
                    ReportFrequency.FiscalYear -> stringResource(R.string.report_settings_report_frequency_fiscal_year)
                }
            }

            ReportSettings.AtLeastOneReceiver -> {
                val receivers = configuration.receivers
                if (receivers == null) {
                    stringResource(R.string.report_settings_receivers_all_not_empty_receiver)
                } else {
                    var value =
                        receivers.map { database.receiverDao[it] }.mapNotNull { it?.name }
                            .take(3).joinToString(", ")
                    if (receivers.size > 3) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.SplitCategories -> {
                stringResource(
                    if (configuration.splitCategories()) R.string.report_settings_split_categories_true else R.string.report_settings_split_categories_false
                )
            }

            ReportSettings.SeveralCategories -> {
                var categories = configuration.categories
                if (categories == null) {
                    val topCategories = database.categoryDao.getTopFrequentCategories(5)
                    if (topCategories.isNotEmpty()) {
                        categories = topCategories.map { it.id }
                    }
                }
                if (categories == null) {
                    "???"
                } else {
                    var value =
                        categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                            .take(3).joinToString(", ")
                    if (categories.size > 3) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.IncludeSubcategories -> {
                stringResource(if (viewModel!!.configuration.includeSubcategories()) R.string.report_settings_include_subcategories_true else R.string.report_settings_include_subcategories_false)
            }

            ReportSettings.SplitProjects -> {
                stringResource(
                    if (configuration.splitProjects()) R.string.report_settings_split_projects_true else R.string.report_settings_split_projects_false
                )
            }

            ReportSettings.Tags -> {
                val tags = configuration.tags
                if (tags == null) {
                    stringResource(
                        if (configuration.withoutTags()) R.string.report_settings_tags_with_or_without else R.string.report_settings_tags_with_any_tag_only
                    )
                } else {
                    val tagNames = ArrayList<String>()
                    val withoutTags = configuration.withoutTags()
                    if (withoutTags) {
                        tagNames.add(getString(R.string.report_settings_tags_without_tags_state))
                    }
                    tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
                    var idx =
                        min(3, tagNames.size - if (withoutTags && tags.isNotEmpty()) 1 else 0)
                    idx = max(0, idx)
                    var value = tagNames.subList(0, idx).joinToString(", ")
                    if (tags.size > min(if (withoutTags) 2 else 3, tags.size)) {
                        value += ", ..."
                    }
                    value
                }
            }

            ReportSettings.AtLeastOneTag -> {
                val tags = configuration.tags
                if (tags == null) {
                    stringResource(R.string.report_settings_tags_all_tags)
                } else {
                    val tagNames = ArrayList<String>()
                    tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
                    val idx = min(3, tagNames.size)
                    var value = tagNames.subList(0, idx).joinToString(", ")
                    if (tags.size > min(3, tags.size)) {
                        value += ", ..."
                    }
                    value
                }
            }

            else -> "<$settings>"
        }
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateMenu() {
        optionsMenu?.findItem(R.id.save_new_report)?.isEnabled = viewModel!!.configuration.changed()
        optionsMenu?.findItem(R.id.replace_existing_report)?.isEnabled =
            viewModel!!.configuration.changed()
    }

    private fun settingsItemClick(reportSettings: ReportSettings, title: String) {
        val configuration = viewModel!!.configuration
        when (reportSettings) {
            ReportSettings.Dates -> {
                val dialog = ReportDateRangeDialogFragment().apply {
                    arguments = bundleOf("presenter" to viewModel!!.presenter!!)
                }
                dialog.setOnApply { refresh(reportSettings) }
                dialog.show(requireActivity().supportFragmentManager, "ReportDateRangeEditDialog")
            }

            ReportSettings.Accounts, ReportSettings.SeveralAccounts -> lifecycleScope.launch {
                AccountsSelectionDialogFragment.select(
                    viewModel!!.presenter!!,
                    requireActivity().supportFragmentManager,
                    reportSettings == ReportSettings.SeveralAccounts
                )
                    .collect { refresh(reportSettings) }
            }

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

            ReportSettings.TransactionConfirmStatus -> {
                val items = arrayOfNulls<CharSequence>(3)
                items[0] =
                    getString(R.string.report_settings_transaction_confirmation_status_any_transaction)
                items[1] =
                    getString(R.string.report_settings_transaction_confirmation_status_confirmed_transactions)
                items[2] =
                    getString(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions)
                //Arrays.asList().toArray(new CharSequence[4]);
                AlertDialog.Builder(requireContext())
                    .setTitle(title)
                    .setSingleChoiceItems(
                        items,
                        configuration.confirmation().ordinal
                    ) { dialogInterface: DialogInterface, what: Int ->
                        configuration.setConfirmStatus(ConfirmStatus.entries[what])
                        dialogInterface.dismiss()
                        refresh(reportSettings)
                    }
                    .show()
            }

            ReportSettings.ReportCurrency -> {
                lifecycleScope.launch {
                    val currencies = database.currencyRepo.observeAll.first()
                    val titles = currencies.map { String.format("%s, %s", it.name, it.suffix) }
                        .toTypedArray()
                    val currentId = configuration.currencyId
                    val index = if (currentId.isEmpty())
                        currencies.indexOfFirst { it.isMain }
                    else
                        currencies.indexOfFirst { it.id == currentId }
                    AlertDialog.Builder(requireContext())
                        .setTitle(title)
                        .setSingleChoiceItems(
                            titles,
                            index
                        ) { dialogInterface: DialogInterface, what: Int ->
                            val (id) = currencies[what]
                            configuration.currencyId = id
                            dialogInterface.dismiss()
                            refresh(reportSettings)
                        }
                        .show()
                }
            }

            ReportSettings.ReportFrequency -> {
                val items = arrayOf(
                    getString(R.string.report_settings_report_frequency_day),
                    getString(R.string.report_settings_report_frequency_week),
                    getString(R.string.report_settings_report_frequency_month),
                    getString(R.string.report_settings_report_frequency_year),
                    getString(R.string.report_settings_report_frequency_fiscal_year)
                )
                //Arrays.asList().toArray(new CharSequence[4]);
                AlertDialog.Builder(requireContext())
                    .setTitle(title)
                    .setSingleChoiceItems(
                        items,
                        viewModel!!.frequency.ordinal
                    ) { dialogInterface: DialogInterface, what: Int ->
                        configuration.setReportFrequency(ReportFrequency.entries[what])
                        dialogInterface.dismiss()
                        refresh(reportSettings)
                    }
                    .show()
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
        val settings = viewModel!!.getReportSettings()
        for (i in settings.indices) {
            if (settings[i] == settingsItem) {
                _binding?.reportSettingsRecyclerView?.adapter?.notifyItemChanged(i)
                break
            }
        }
        updateMenu()
    }

    private inner class ReportSettingsHolder(
        inflater: LayoutInflater,
        parent: ViewGroup,
        private val onClick: (ReportSettings, String) -> Unit
    ) : RecyclerView.ViewHolder(
        inflater.inflate(
            R.layout.list_item_report_settings,
            parent,
            false
        )
    ) {
        private lateinit var mReportSettings: ReportSettings
        private val titleTextView: TextView = itemView.findViewById(R.id.settings_title)
        private val valueTextView: TextView = itemView.findViewById(R.id.settings_value)

        fun bind(reportSettings: ReportSettings) {
            mReportSettings = reportSettings
            val configuration = viewModel!!.configuration
            when (mReportSettings) {
                ReportSettings.Dates -> {
                    titleTextView.setText(R.string.report_settings_dates)
                    when (val dateRange = viewModel!!.dateRange) {
                        ReportDateRange.Months1 -> valueTextView.setText(R.string.report_settings_dates_month1)
                        ReportDateRange.PrevMonth -> valueTextView.setText(R.string.report_settings_dates_prev_month)
                        ReportDateRange.Months3 -> valueTextView.setText(R.string.report_settings_dates_months3)
                        ReportDateRange.HalfYear -> valueTextView.setText(R.string.report_settings_dates_half_year)
                        ReportDateRange.Year -> valueTextView.setText(R.string.report_settings_dates_year)
                        ReportDateRange.FiscalYear -> valueTextView.setText(R.string.report_settings_dates_fiscal_year)
                        ReportDateRange.AllTheTime -> valueTextView.setText(R.string.report_settings_dates_all_the_time)
                        ReportDateRange.Custom -> {
                            val dates = arrayOfNulls<Date>(2)
                            configuration.getDateRange(dates, dateRange)
                            val dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT)
                            valueTextView.text = String.format(
                                "%s - %s",
                                dateFormat.format(dates[0]!!),
                                dateFormat.format(dates[1]!!)
                            )
                        }
                    }
                }

                ReportSettings.Accounts, ReportSettings.SeveralAccounts -> {
                    titleTextView.setText(R.string.report_settings_accounts)
                    var accounts = configuration.accounts
                    if (accounts == null && reportSettings == ReportSettings.SeveralAccounts) {
                        val ids: MutableList<UUID> = ArrayList()
                        for ((id, _, _, _, _, isOpen) in database.accountDao.all()) {
                            if (!isOpen) continue
                            if (ids.size >= 3) break
                            ids.add(id)
                        }
                        if (ids.isNotEmpty()) {
                            accounts = ids
                        }
                    }
                    if (accounts == null) {
                        if (reportSettings == ReportSettings.Accounts) valueTextView.setText(R.string.report_settings_accounts_all_accounts) else valueTextView.setText(
                            R.string.report_settings_accounts_no_accounts
                        )
                    } else {
                        var value =
                            accounts.map { database.accountDao[it] }.mapNotNull { it?.name }.take(3)
                                .joinToString(", ")
                        if (accounts.size > 3) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.Categories -> {
                    titleTextView.setText(R.string.report_settings_categories)
                    val categories = configuration.categories
                    val includeEmpty = configuration.considerEmptyCategory()
                    if (categories == null) {
                        if (includeEmpty) {
                            valueTextView.setText(R.string.report_settings_categories_any_category)
                        } else {
                            valueTextView.setText(R.string.report_settings_categories_all_not_empty_category)
                        }
                    } else {
                        val categoryNames = ArrayList<String>()
                        if (includeEmpty) {
                            categoryNames.add(getString(R.string.report_settings_categories_empty_category))
                        }
                        categoryNames.addAll(categories.mapNotNull { database.categoryDao[it]?.name })
                        var idx = min(3, categoryNames.size - if (includeEmpty) 1 else 0)
                        idx = max(0, idx)
                        var value = categoryNames.subList(0, idx).joinToString(", ")
                        if (categories.size > min(if (includeEmpty) 2 else 3, categories.size)) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.Projects -> {
                    titleTextView.setText(R.string.report_settings_projects)
                    val projects = configuration.projects
                    val includeEmpty = configuration.considerEmptyProject()
                    if (projects == null) {
                        if (includeEmpty) {
                            valueTextView.setText(R.string.report_settings_projects_any_project)
                        } else {
                            valueTextView.setText(R.string.report_settings_projects_all_not_empty_project)
                        }
                    } else {
                        val projectNames = ArrayList<String>()
                        if (includeEmpty) {
                            projectNames.add(getString(R.string.report_settings_projects_empty_project))
                        }
                        projectNames.addAll(projects.mapNotNull { database.projectDao[it]?.name })
                        var idx = min(3, projectNames.size - if (includeEmpty) 1 else 0)
                        idx = max(0, idx)
                        var value = projectNames.subList(0, idx).joinToString(", ")
                        if (projects.size > min(if (includeEmpty) 2 else 3, projects.size)) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.Receivers -> {
                    titleTextView.setText(R.string.report_settings_receivers)
                    val receivers = configuration.receivers
                    val includeEmpty = configuration.considerEmptyReceiver()
                    if (receivers == null) {
                        if (includeEmpty) {
                            valueTextView.setText(R.string.report_settings_receivers_any_receiver)
                        } else {
                            valueTextView.setText(R.string.report_settings_receivers_all_not_empty_receiver)
                        }
                    } else {
                        val receiverNames = ArrayList<String>()
                        if (includeEmpty) {
                            receiverNames.add(getString(R.string.report_settings_receivers_empty_receiver))
                        }
                        receiverNames.addAll(receivers.mapNotNull { database.receiverDao[it]?.name })
                        var idx = min(3, receiverNames.size - if (includeEmpty) 1 else 0)
                        idx = max(0, idx)
                        var value = receiverNames.subList(0, idx).joinToString(", ")
                        if (receivers.size > min(if (includeEmpty) 2 else 3, receivers.size)) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.AtLeastOneProject -> {
                    titleTextView.setText(R.string.report_settings_at_least_one_project)
                    val projects = configuration.projects
                    if (projects == null) {
                        valueTextView.setText(R.string.report_settings_projects_all_not_empty_project)
                    } else {
                        var value =
                            projects.map { database.projectDao[it] }.mapNotNull { it?.name }.take(3)
                                .joinToString(", ")
                        if (projects.size > 3) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.IncomeCategories -> {
                    titleTextView.setText(R.string.report_settings_income_categories)
                    val categories = configuration.categories
                    if (categories == null) {
                        valueTextView.setText(R.string.report_settings_categories_all_income_categories)
                    } else {
                        var value =
                            categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                                .take(3).joinToString(", ")
                        if (categories.size > 3) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.ExpenseCategories -> {
                    titleTextView.setText(R.string.report_settings_expense_categories)
                    val categories = configuration.categories
                    if (categories == null) {
                        valueTextView.setText(R.string.report_settings_categories_all_expense_categories)
                    } else {
                        var value =
                            categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                                .take(3).joinToString(", ")
                        if (categories.size > 3) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.TransactionConfirmStatus -> {
                    titleTextView.setText(R.string.report_settings_transaction_confirmation_status)
                    when (configuration.confirmation()) {
                        ConfirmStatus.AnyTransaction -> valueTextView.setText(R.string.report_settings_transaction_confirmation_status_any_transaction)
                        ConfirmStatus.ConfirmedTransactions -> valueTextView.setText(R.string.report_settings_transaction_confirmation_status_confirmed_transactions)
                        ConfirmStatus.NotConfirmedTransactions -> valueTextView.setText(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions)
                    }
                }

                ReportSettings.ReportCurrency -> {
                    titleTextView.setText(R.string.report_settings_report_currency)
                    val currencyId = configuration.currencyId
                    lifecycleScope.launch {
                        if (currencyId.isEmpty() || currencyId == database.currencyRepo.mainCurrency.first().id) {
                            valueTextView.setText(R.string.currency_maincurrency)
                        } else {
                            val currency = database.currencyDao[currencyId]
                                ?: database.currencyRepo.mainCurrency.firstOrNull()
                                ?: database.currencyRepo.observeAll.first().firstOrNull()
                                ?: Currency(
                                    "<empty currency>",
                                    "<>",
                                    2,
                                    "?",
                                    prefix = false,
                                    main = true
                                )
                            valueTextView.text =
                                String.format("%s, %s", currency.name, currency.suffix)
                        }
                    }
                }

                ReportSettings.ReportFrequency -> {
                    titleTextView.setText(R.string.report_settings_report_frequency)
                    when (viewModel!!.frequency) {
                        ReportFrequency.Day -> valueTextView.setText(R.string.report_settings_report_frequency_day)
                        ReportFrequency.Week -> valueTextView.setText(R.string.report_settings_report_frequency_week)
                        ReportFrequency.Month -> valueTextView.setText(R.string.report_settings_report_frequency_month)
                        ReportFrequency.Year -> valueTextView.setText(R.string.report_settings_report_frequency_year)
                        ReportFrequency.FiscalYear -> valueTextView.setText(R.string.report_settings_report_frequency_fiscal_year)
                    }
                }

                ReportSettings.AtLeastOneReceiver -> {
                    titleTextView.setText(R.string.report_settings_at_least_one_receiver)
                    val receivers = configuration.receivers
                    if (receivers == null) {
                        valueTextView.setText(R.string.report_settings_receivers_all_not_empty_receiver)
                    } else {
                        var value =
                            receivers.map { database.receiverDao[it] }.mapNotNull { it?.name }
                                .take(3).joinToString(", ")
                        if (receivers.size > 3) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.SplitCategories -> {
                    titleTextView.setText(R.string.report_settings_split_categories)
                    valueTextView.setText(
                        if (configuration.splitCategories()) R.string.report_settings_split_categories_true else R.string.report_settings_split_categories_false
                    )
                }

                ReportSettings.SeveralCategories -> {
                    titleTextView.setText(R.string.report_settings_several_categories)
                    var categories = configuration.categories
                    if (categories == null) {
                        val topCategories = database.categoryDao.getTopFrequentCategories(5)
                        if (topCategories.isNotEmpty()) {
                            categories = topCategories.map { it.id }
                        }
                    }
                    if (categories == null) {
                        valueTextView.text = "???"
                    } else {
                        var value =
                            categories.map { database.categoryDao[it] }.mapNotNull { it?.name }
                                .take(3).joinToString(", ")
                        if (categories.size > 3) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.IncludeSubcategories -> {
                    titleTextView.setText(R.string.report_settings_include_subcategories)
                    valueTextView.setText(if (viewModel!!.configuration.includeSubcategories()) R.string.report_settings_include_subcategories_true else R.string.report_settings_include_subcategories_false)
                }

                ReportSettings.SplitProjects -> {
                    titleTextView.setText(R.string.report_settings_split_projects)
                    valueTextView.setText(
                        if (configuration.splitProjects()) R.string.report_settings_split_projects_true else R.string.report_settings_split_projects_false
                    )
                }

                ReportSettings.Tags -> {
                    titleTextView.setText(R.string.transaction_editor_field_tags)
                    val tags = configuration.tags
                    if (tags == null) {
                        valueTextView.setText(
                            if (configuration.withoutTags()) R.string.report_settings_tags_with_or_without else R.string.report_settings_tags_with_any_tag_only
                        )
                    } else {
                        val tagNames = ArrayList<String>()
                        val withoutTags = configuration.withoutTags()
                        if (withoutTags) {
                            tagNames.add(getString(R.string.report_settings_tags_without_tags_state))
                        }
                        tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
                        var idx =
                            min(3, tagNames.size - if (withoutTags && tags.isNotEmpty()) 1 else 0)
                        idx = max(0, idx)
                        var value = tagNames.subList(0, idx).joinToString(", ")
                        if (tags.size > min(if (withoutTags) 2 else 3, tags.size)) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                ReportSettings.AtLeastOneTag -> {
                    titleTextView.setText(R.string.transaction_editor_field_tags)
                    val tags = configuration.tags
                    if (tags == null) {
                        valueTextView.setText(R.string.report_settings_tags_all_tags)
                    } else {
                        val tagNames = ArrayList<String>()
                        tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
                        val idx = min(3, tagNames.size)
                        var value = tagNames.subList(0, idx).joinToString(", ")
                        if (tags.size > min(3, tags.size)) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }

                else -> {
                    titleTextView.setText(R.string.report_settings_unknown)
                    @SuppressLint("SetTextI18n")
                    valueTextView.text = "<${mReportSettings}>"
                }
            }
        }

        init {
            itemView.setOnClickListener {
                onClick.invoke(
                    mReportSettings,
                    titleTextView.text.toString()
                )
            }
        }
    }

    private inner class ReportSettingsAdapter(
        private val mItems: Array<ReportSettings>,
        private val onItemClick: (ReportSettings, String) -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount(): Int = mItems.size

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            (holder as ReportSettingsHolder).bind(mItems[position])
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ReportSettingsHolder(layoutInflater, parent, onItemClick)
        }
    }

    companion object {
        fun newInstance(presenter: ReportPresenter): ReportSettingsFragment =
            ReportSettingsFragment().apply {
                arguments = bundleOf("presenter" to presenter)
            }
    }
}
