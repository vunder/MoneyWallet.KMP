package ru.alexeystarchikov.moneywallet.Reports

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.DialogInterface
import android.os.Bundle
import android.text.TextUtils
import android.view.*
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.Models.*
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.dialogs.AccountsSelectionDialogFragment.Companion.select
import ru.alexeystarchikov.moneywallet.Reports.dialogs.CategoriesSelectionDialogFragment.Companion.select
import ru.alexeystarchikov.moneywallet.Reports.dialogs.NewCustomReportDialogFragment.Companion.createCustomReport
import ru.alexeystarchikov.moneywallet.Reports.dialogs.ProjectsSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.dialogs.ReceiversSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.dialogs.ReportDateRangeDialogFragment
import ru.alexeystarchikov.moneywallet.Reports.dialogs.TagsSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportSettingsBinding
import java.text.DateFormat
import java.util.*
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

class ReportSettingsFragment : Fragment() {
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

        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
        }
        setHasOptionsMenu(true)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentReportSettingsBinding.inflate(inflater, container, false)

        val adapter = ReportSettingsAdapter(viewModel!!.getReportSettings())
        binding.reportSettingsRecyclerView.layoutManager = LinearLayoutManager(context)
        binding.reportSettingsRecyclerView.adapter = adapter

        return binding.root
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.menu_report_settings, menu)
        optionsMenu = menu
        updateMenu()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.save_new_report -> {
                if (activity != null) {
                    createCustomReport(requireActivity().supportFragmentManager)
                            .doOnSuccess { presenter ->
                                viewModel!!.saveNewReport(requireActivity(), presenter!!)
                                ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java).addCustomReport(viewModel!!.presenter!!)
                                updateMenu()
                            }
                            .subscribe()
                }
                return true
            }
            R.id.replace_existing_report -> {
                viewModel!!.saveCurrentConfiguration(requireContext())
                updateMenu()
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateMenu() {
        optionsMenu!!.findItem(R.id.save_new_report).isEnabled = viewModel!!.configuration.changed()
        optionsMenu!!.findItem(R.id.replace_existing_report).isEnabled = viewModel!!.configuration.changed()
    }

    private inner class ReportSettingsHolder(inflater: LayoutInflater, parent: ViewGroup) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_settings, parent, false)), View.OnClickListener {
        private var mReportSettings: ReportSettings? = null
        private val titleTextView: TextView = itemView.findViewById(R.id.settings_title)
        private val valueTextView: TextView = itemView.findViewById(R.id.settings_value)

        fun bind(reportSettings: ReportSettings?) {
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
                        ReportDateRange.AllTheTime -> valueTextView.setText(R.string.report_settings_dates_all_the_time)
                        else -> {
                            val dates = arrayOfNulls<Date>(2)
                            configuration.getDateRange(dates, dateRange)
                            val dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT)
                            valueTextView.text = String.format("%s - %s", dateFormat.format(dates[0]!!), dateFormat.format(dates[1]!!))
                        }
                    }
                }
                ReportSettings.Accounts, ReportSettings.SeveralAccounts -> {
                    titleTextView.setText(R.string.report_settings_accounts)
                    var accounts = configuration.accounts
                    if (accounts == null && reportSettings == ReportSettings.SeveralAccounts) {
                        val ids: MutableList<Int> = ArrayList()
                        for ((id, _, _, _, _, isOpen) in database.accountDao.all()) {
                            if (!isOpen) continue
                            if (ids.size >= 3) break
                            ids.add(id)
                        }
                        if (ids.isNotEmpty()) {
                            accounts = ids.toIntArray()
                        }
                    }
                    if (accounts == null) {
                        if (reportSettings == ReportSettings.Accounts) valueTextView.setText(R.string.report_settings_accounts_all_accounts) else valueTextView.setText(R.string.report_settings_accounts_no_accounts)
                    } else {
                        val names: MutableList<String?> = ArrayList()
                        var i = 0
                        while (i < accounts.size && names.size < 3) {
                            val account = database.accountDao[accounts[i]]
                            if (account != null) {
                                names.add(account.name)
                            }
                            ++i
                        }
                        var value = TextUtils.join(", ", names)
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
                        val categoryNames: MutableList<String?> = ArrayList()
                        if (includeEmpty) {
                            categoryNames.add(getString(R.string.report_settings_categories_empty_category))
                        }
                        for (id in categories) {
                            val category = database.categoryDao[id]
                            if (category != null) {
                                categoryNames.add(category.name)
                            }
                        }
                        var idx = min(2, categoryNames.size - if (includeEmpty) 1 else 0)
                        idx = max(0, idx)
                        var value = TextUtils.join(", ", categoryNames.subList(0, idx))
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
                        val projectNames: MutableList<String?> = ArrayList()
                        if (includeEmpty) {
                            projectNames.add(getString(R.string.report_settings_projects_empty_project))
                        }
                        for (id in projects) {
                            projectNames.add(database.projectDao[id]!!.name)
                        }
                        var idx = min(2, projectNames.size - if (includeEmpty) 1 else 0)
                        idx = max(0, idx)
                        var value = TextUtils.join(", ", projectNames.subList(0, idx))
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
                        val receiverNames: MutableList<String?> = ArrayList()
                        if (includeEmpty) {
                            receiverNames.add(getString(R.string.report_settings_receivers_empty_receiver))
                        }
                        for (id in receivers) {
                            receiverNames.add(database.receiverDao[id]!!.name)
                        }
                        var idx = min(2, receiverNames.size - if (includeEmpty) 1 else 0)
                        idx = max(0, idx)
                        var value = TextUtils.join(", ", receiverNames.subList(0, idx))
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
                        val names: MutableList<String?> = ArrayList()
                        var i = 0
                        while (i < projects.size && names.size < 3) {
                            val project = database.projectDao[projects[i]]
                            if (project != null) {
                                names.add(project.name)
                            }
                            ++i
                        }
                        var value = TextUtils.join(", ", names)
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
                        val names: MutableList<String?> = ArrayList()
                        var i = 0
                        while (i < categories.size && names.size < 3) {
                            val category = database.categoryDao[categories[i]]
                            if (category != null) {
                                names.add(category.name)
                            }
                            ++i
                        }
                        var value = TextUtils.join(", ", names)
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
                        val names: MutableList<String?> = ArrayList()
                        var i = 0
                        while (i < categories.size && names.size < 3) {
                            val category = database.categoryDao[categories[i]]
                            if (category != null) {
                                names.add(category.name)
                            }
                            ++i
                        }
                        var value = TextUtils.join(", ", names)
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
                    if (currencyId <= 0 || currencyId == database.currencyDao.mainCurrency!!.id) {
                        valueTextView.setText(R.string.currency_maincurrency)
                    } else {
                        val currency = database.currencyDao[currencyId]
                        valueTextView.text = String.format("%s, %s", currency!!.name, currency.suffix)
                    }
                }
                ReportSettings.ReportFrequency -> {
                    titleTextView.setText(R.string.report_settings_report_frequency)
                    when (viewModel!!.frequency) {
                        ReportFrequency.Day -> valueTextView.setText(R.string.report_settings_report_frequency_day)
                        ReportFrequency.Week -> valueTextView.setText(R.string.report_settings_report_frequency_week)
                        ReportFrequency.Month -> valueTextView.setText(R.string.report_settings_report_frequency_month)
                        ReportFrequency.Year -> valueTextView.setText(R.string.report_settings_report_frequency_year)
                    }
                }
                ReportSettings.AtLeastOneReceiver -> {
                    titleTextView.setText(R.string.report_settings_at_least_one_receiver)
                    val receivers = configuration.receivers
                    if (receivers == null) {
                        valueTextView.setText(R.string.report_settings_receivers_all_not_empty_receiver)
                    } else {
                        val receiverNames = arrayOfNulls<String>(min(receivers.size, 3))
                        var i = 0
                        while (i < receiverNames.size) {
                            receiverNames[i] = database.receiverDao[receivers[i]]!!.name
                            ++i
                        }
                        var value = TextUtils.join(", ", receiverNames)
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
                            categories = topCategories.map { it.id }.toIntArray()
                        }
                    }
                    if (categories == null) {
                        valueTextView.text = "???"
                    } else {
                        val categoryNames = arrayOfNulls<String>(min(categories.size, 3))
                        var i = 0
                        while (i < categoryNames.size) {
                            categoryNames[i] = database.categoryDao[categories[i]]!!.name
                            ++i
                        }
                        var value = TextUtils.join(", ", categoryNames)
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
                        valueTextView.setText(if (configuration.withoutTags()) R.string.report_settings_tags_with_or_without else R.string.report_settings_tags_with_any_tag_only
                        )
                    } else {
                        val tagNames: MutableList<String?> = ArrayList()
                        val withoutTags = configuration.withoutTags()
                        if (withoutTags) {
                            tagNames.add(getString(R.string.report_settings_tags_without_tags_state))
                        }
                        for (id in tags) {
                            tagNames.add(database.tagDao[id]!!.name)
                        }
                        var idx = min(2, tagNames.size - if (withoutTags) 1 else 0)
                        idx = max(0, idx)
                        var value = TextUtils.join(", ", tagNames.subList(0, idx))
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
                        val tagNames: MutableList<String?> = ArrayList()
                        for (id in tags) {
                            tagNames.add(database.tagDao[id]!!.name)
                        }
                        val idx = min(3, tagNames.size)
                        var value = TextUtils.join(", ", tagNames.subList(0, idx))
                        if (tags.size > min(3, tags.size)) {
                            value += ", ..."
                        }
                        valueTextView.text = value
                    }
                }
                else -> {
                    titleTextView.setText(R.string.report_settings_unknown)
                    @SuppressLint("SetTextI18n")
                    valueTextView.text = "<${mReportSettings.toString()}>"
                }
            }
        }

        override fun onClick(view: View) {
            if (activity == null) return
            val configuration = viewModel!!.configuration
            when (mReportSettings) {
                ReportSettings.Dates -> {
                    val dialog = ReportDateRangeDialogFragment()
                    dialog.setOnApply { refresh() }
                    dialog.show(activity!!.supportFragmentManager, "ReportDateRangeEditDialog")
                }
                ReportSettings.Accounts, ReportSettings.SeveralAccounts -> select(activity!!.supportFragmentManager)
                        .doOnSuccess { refresh() }
                        .subscribe()
                ReportSettings.Categories, ReportSettings.IncomeCategories, ReportSettings.ExpenseCategories, ReportSettings.SeveralCategories -> select(
                        activity!!.supportFragmentManager,
                        mReportSettings!!,
                        if (mReportSettings == ReportSettings.SeveralCategories) 5 else null
                )
                        .doOnSuccess { refresh() }
                        .subscribe()
                ReportSettings.Projects, ReportSettings.AtLeastOneProject -> ProjectsSelectionDialogFragment.select(
                        activity!!.supportFragmentManager,
                        mReportSettings == ReportSettings.Projects
                )
                        .doOnSuccess { refresh() }
                        .subscribe()
                ReportSettings.Receivers, ReportSettings.AtLeastOneReceiver -> ReceiversSelectionDialogFragment.select(
                        activity!!.supportFragmentManager,
                        mReportSettings == ReportSettings.Receivers
                )
                        .doOnSuccess { refresh() }
                        .subscribe()
                ReportSettings.TransactionConfirmStatus -> {
                    val items = arrayOfNulls<CharSequence>(3)
                    items[0] = getString(R.string.report_settings_transaction_confirmation_status_any_transaction)
                    items[1] = getString(R.string.report_settings_transaction_confirmation_status_confirmed_transactions)
                    items[2] = getString(R.string.report_settings_transaction_confirmation_status_not_confirmed_transactions)
                    //Arrays.asList().toArray(new CharSequence[4]);
                    AlertDialog.Builder(activity)
                            .setTitle(titleTextView.text)
                            .setSingleChoiceItems(items, configuration.confirmation().ordinal) { dialogInterface: DialogInterface, what: Int ->
                                configuration.setConfirmStatus(ConfirmStatus.values()[what])
                                dialogInterface.dismiss()
                                refresh()
                            }
                            .show()
                }
                ReportSettings.ReportCurrency -> {
                    val currencies = database.currencyDao.all
                    val titles = arrayOfNulls<String>(currencies.size)
                    var index = -1
                    val currentId = configuration.currencyId
                    var i = 0
                    while (i < currencies.size) {
                        titles[i] = String.format("%s, %s", currencies[i].name, currencies[i].suffix)
                        if (currencies[i].id == currentId || currentId == -1 && currencies[i].isMain) {
                            index = i
                        }
                        ++i
                    }
                    AlertDialog.Builder(activity)
                            .setTitle(titleTextView.text)
                            .setSingleChoiceItems(titles, index) { dialogInterface: DialogInterface, what: Int ->
                                val (id) = currencies[what]
                                configuration.currencyId = id
                                dialogInterface.dismiss()
                                refresh()
                            }
                            .show()
                }
                ReportSettings.ReportFrequency -> {
                    val items = arrayOf(
                            getString(R.string.report_settings_report_frequency_day),
                            getString(R.string.report_settings_report_frequency_week),
                            getString(R.string.report_settings_report_frequency_month),
                            getString(R.string.report_settings_report_frequency_year),
                    )
                    //Arrays.asList().toArray(new CharSequence[4]);
                    AlertDialog.Builder(activity)
                            .setTitle(titleTextView.text)
                            .setSingleChoiceItems(items, viewModel!!.frequency.ordinal) { dialogInterface: DialogInterface, what: Int ->
                                configuration.setReportFrequency(ReportFrequency.values()[what])
                                dialogInterface.dismiss()
                                refresh()
                            }
                            .show()
                }
                ReportSettings.SplitCategories -> {
                    val items = arrayOf(
                            getString(R.string.report_settings_split_categories_false),
                            getString(R.string.report_settings_split_categories_true)
                    )
                    //Arrays.asList().toArray(new CharSequence[4]);
                    AlertDialog.Builder(activity)
                            .setTitle(titleTextView.text)
                            .setSingleChoiceItems(items, if (configuration.splitCategories()) 1 else 0) { dialogInterface: DialogInterface, what: Int ->
                                configuration.setSplitCategories(what == 1)
                                dialogInterface.dismiss()
                                refresh()
                            }
                            .show()
                }
                ReportSettings.IncludeSubcategories -> {
                    val items = arrayOf(
                            getString(R.string.report_settings_include_subcategories_false),
                            getString(R.string.report_settings_include_subcategories_true)
                    )
                    //Arrays.asList().toArray(new CharSequence[4]);
                    AlertDialog.Builder(activity)
                            .setTitle(titleTextView.text)
                            .setSingleChoiceItems(items, if (configuration.includeSubcategories()) 1 else 0) { dialogInterface: DialogInterface, what: Int ->
                                configuration.setIncludeSubcategories(what == 1)
                                dialogInterface.dismiss()
                                refresh()
                            }
                            .show()
                }
                ReportSettings.SplitProjects -> {
                    val items = arrayOf(
                            getString(R.string.report_settings_split_projects_false),
                            getString(R.string.report_settings_split_projects_true)
                    )
                    AlertDialog.Builder(activity)
                            .setTitle(titleTextView.text)
                            .setSingleChoiceItems(items, if (configuration.splitProjects()) 1 else 0) { dialogInterface: DialogInterface, what: Int ->
                                configuration.setSplitProjects(what == 1)
                                dialogInterface.dismiss()
                                refresh()
                            }
                            .show()
                }
                ReportSettings.Tags, ReportSettings.AtLeastOneTag -> TagsSelectionDialogFragment.select(activity!!.supportFragmentManager, mReportSettings == ReportSettings.Tags)
                        .doOnSuccess { refresh() }
                        .subscribe()
                else -> {
                }
            }
        }

        private fun refresh() {
            val settings = viewModel!!.getReportSettings()
            for (i in settings!!.indices) {
                if (settings[i] == mReportSettings && binding.reportSettingsRecyclerView.adapter != null) {
                    binding.reportSettingsRecyclerView.adapter!!.notifyItemChanged(i)
                    break
                }
            }
            updateMenu()
            return
        }

        init {
            itemView.setOnClickListener(this)
        }
    }

    private inner class ReportSettingsAdapter(private val mItems: Array<ReportSettings?>?) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount(): Int {
            return mItems!!.size
        }

        override fun getItemViewType(position: Int): Int {
            return mItems!![position]!!.getInt()
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            (holder as ReportSettingsHolder).bind(mItems!![position])
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ReportSettingsHolder(layoutInflater, parent)
        }
    }

    companion object {
        fun newInstance(): ReportSettingsFragment =
                ReportSettingsFragment().apply {
                    arguments = Bundle()
                }
    }
}
