package ru.alexeystarchikov.moneywallet.main_screen.budgets

import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.AdapterView.OnItemSelectedListener
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentBudgetBinding
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.BudgetAccountSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.BudgetCategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.BudgetDateRangeDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.BudgetProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.BudgetReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetAccount
import ru.alexeystarchikov.moneywallet.models.BudgetCategory
import ru.alexeystarchikov.moneywallet.models.BudgetProject
import ru.alexeystarchikov.moneywallet.models.BudgetReceiver
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.BudgetTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.math.BigDecimal
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

@AndroidEntryPoint
class BudgetFragment : FragmentBase() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var tracer: AppTracer

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private var mBudget: Budget? = null
    private var mCurrency: Currency? = null
    private var mBudgetCategories: MutableList<Category> = ArrayList()
    private var mBudgetProjects: MutableList<Project?> = ArrayList()
    private var mBudgetAccounts: MutableList<Account> = ArrayList()
    private var mBudgetReceivers: MutableList<Receiver?> = ArrayList()
    private var _binding: FragmentBudgetBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val budgetId = arguments?.getUUID(ARG_BUDGET_ID) ?: emptyGuid()
        tracer.event("Budget", mapOf("mode" to if (budgetId.isNotEmpty()) "Edit" else "New"))
        activity?.setTitle(if (budgetId.isNotEmpty()) R.string.budget_edit_title else R.string.budget_create_title)
        if (context != null) {
            mBudget = if (budgetId.isNotEmpty()) mDatabase.budgetDao[budgetId] else Budget()
            if (budgetId.isNotEmpty()) {
                mBudgetCategories = mDatabase.budgetDao.getCategories(budgetId).toMutableList()
                mBudgetProjects = mDatabase.budgetDao.getProjects(budgetId).toMutableList()
                if (mDatabase.budgetDao.hasNullProject(budgetId)) {
                    mBudgetProjects.add(null)
                }
                mBudgetAccounts = mDatabase.budgetDao.getAccounts(budgetId).toMutableList()
                mBudgetReceivers = mDatabase.budgetDao.getReceivers(budgetId).toMutableList()
                if (mDatabase.budgetDao.hasNullReceiver(budgetId)) {
                    mBudgetReceivers.add(null)
                }
            }
        } else {
            mBudget = Budget()
        }
        if (savedInstanceState != null) {
            mBudget!!.name = savedInstanceState.getString(FIELD_NAME, "")
            mBudget!!.type = BudgetTypeTypeConverter.toEnum(savedInstanceState.getInt(FIELD_TYPE))
            mBudget!!.limit =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    savedInstanceState.getSerializable(FIELD_LIMIT, BigDecimal::class.java)!!
                else
                    savedInstanceState.getSerializable(FIELD_LIMIT) as BigDecimal
            //Categories
            mBudgetCategories.clear()
            savedInstanceState.getStringArray(FIELD_CATEGORIES)?.let { ids ->
                for (stringId in ids) {
                    val id = UUIDTypeConverter.toUUID(stringId)
                    mDatabase.categoryDao[id]?.let { mBudgetCategories.add(it) }
                }
            }
            //Projects
            mBudgetProjects.clear()
            savedInstanceState.getStringArray(FIELD_PROJECTS)?.let { ids ->
                for (stringId in ids) {
                    if (stringId != "null") {
                        val id = UUIDTypeConverter.toUUID(stringId)
                        mDatabase.projectDao[id]?.let { mBudgetProjects.add(it) }
                    } else {
                        mBudgetProjects.add(null)
                    }
                }
            }
            //Accounts
            mBudgetAccounts.clear()
            savedInstanceState.getStringArray(FIELD_ACCOUNTS)?.let { ids ->
                for (stringId in ids) {
                    val id = UUIDTypeConverter.toUUID(stringId)
                    if (id != null)
                        mDatabase.accountDao[id]?.let { mBudgetAccounts.add(it) }
                }
            }
            //Receivers
            mBudgetReceivers.clear()
            savedInstanceState.getStringArray(FIELD_RECEIVERS)?.let { ids ->
                for (stringId in ids) {
                    if (stringId != "null") {
                        val id = UUIDTypeConverter.toUUID(stringId)
                        if (id != null)
                            mBudgetReceivers.add(mDatabase.receiverDao[id])
                    } else {
                        mBudgetReceivers.add(null)
                    }
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentBudgetBinding.inflate(inflater, container, false)
        binding.budgetName.setText(mBudget!!.name)
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.budgetName.collectLatestChange { text ->
                    mBudget?.name = text
                    binding.budgetName.error = null
                }
            }
        }
        if (context != null) {
            val adapter = ArrayAdapter(
                requireContext(), android.R.layout.simple_list_item_1, arrayOf(
                    getString(R.string.budget_type_weekly),
                    getString(R.string.budget_type_monthly),
                    getString(R.string.budget_type_yearly)
                )
            )
            binding.budgetType.adapter = adapter
        }
        binding.budgetType.setSelection(BudgetTypeTypeConverter.toInt(mBudget!!.type))
        binding.budgetType.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(
                adapterView: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                val type = BudgetTypeTypeConverter.toEnum(position)
                if (mBudget!!.type !== type) {
                    mBudget!!.type = BudgetTypeTypeConverter.toEnum(position)
                    updateDateRange()
                }
            }

            override fun onNothingSelected(adapterView: AdapterView<*>?) {
            }
        }
        binding.budgetLimit.setOnClickListener {
            lifecycleScope.launch {
                AmountDialogFragment.compute(
                    requireActivity().supportFragmentManager,
                    mBudget!!.limit,
                    mCurrency!!,
                    true
                )
                    .collect {
                        mBudget!!.limit = it
                        updateLimitText()
                    }
            }
        }

        //Categories
        updateCategories()
        binding.budgetCategories.setOnClickListener {
            lifecycleScope.launch {
                BudgetCategorySelectionDialogFragment.select(
                    requireActivity().supportFragmentManager,
                    mBudgetCategories
                ).collect {
                    mBudgetCategories.clear()
                    mBudgetCategories.addAll(it)
                    updateCategories()
                }
            }
        }
        //Projects
        updateProjects()
        binding.budgetProjects.setOnClickListener {
            lifecycleScope.launch {
                BudgetProjectSelectionDialogFragment.select(
                    requireActivity().supportFragmentManager,
                    mBudgetProjects,
                    true
                ).collect { projects ->
                    mBudgetProjects.clear()
                    mBudgetProjects.addAll(projects)
                    updateProjects()
                }
            }
        }
        //Accounts
        updateAccounts()
        binding.budgetAccounts.setOnClickListener {
            lifecycleScope.launch {
                BudgetAccountSelectionDialogFragment.select(
                    requireActivity().supportFragmentManager,
                    mBudgetAccounts
                ).collect { accounts ->
                    mBudgetAccounts.clear()
                    mBudgetAccounts.addAll(accounts)
                    updateAccounts()
                }
            }
        }
        //Receivers
        updateReceivers()
        binding.budgetReceivers.setOnClickListener {
            lifecycleScope.launch {
                BudgetReceiverSelectionDialogFragment.select(
                    requireActivity().supportFragmentManager,
                    mBudgetReceivers,
                    true
                ).collect { receivers ->
                    mBudgetReceivers.clear()
                    mBudgetReceivers.addAll(receivers)
                    updateReceivers()
                }
            }
        }

        //Date range
        binding.budgetDateRange.setOnClickListener {
            val fragment = BudgetDateRangeDialogFragment.newInstance(
                mBudget!!.type,
                mBudget!!.startDate, mBudget!!.endDate
            )
            fragment.setOnSelectListener { dateStart: Int, dateEnd: Int ->
                mBudget!!.startDate = dateStart
                mBudget!!.endDate = dateEnd
                updateDateRange()
            }
            fragment.show(
                requireActivity().supportFragmentManager,
                "BudgetDateRangeSelectionDialog"
            )
        }
        updateDateRange()
        binding.budgetSave.setOnClickListener { saveBudget() }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            mDatabase.currencyRepo.mainCurrency.collect {
                mCurrency = it
                mCurrency?.setPreserveDecimals(preferenceAccessor.preserveDecimals)
                updateLimitText()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(FIELD_NAME, mBudget!!.name)
        outState.putInt(FIELD_TYPE, BudgetTypeTypeConverter.toInt(mBudget!!.type))
        outState.putSerializable(FIELD_LIMIT, mBudget!!.limit)
        //Categories
        outState.putStringArray(
            FIELD_CATEGORIES,
            mBudgetCategories.map { it.id.asString() }.toTypedArray()
        )
        //Projects
        outState.putStringArray(
            FIELD_PROJECTS,
            mBudgetProjects.map { it?.id?.asString() ?: "null" }.toTypedArray()
        )
        //Accounts
        outState.putStringArray(
            FIELD_ACCOUNTS,
            mBudgetAccounts.map { it.id.asString() }.toTypedArray()
        )
        //Receivers
        outState.putStringArray(
            FIELD_RECEIVERS,
            mBudgetReceivers.map { it?.id?.asString() ?: "null" }.toTypedArray()
        )
    }

    private fun updateLimitText() {
        if (mCurrency != null) {
            binding.budgetLimit.text = mCurrency?.amountToText(mBudget!!.limit)
        }
    }

    private fun updateCategories() {
        if (mBudgetCategories.isEmpty()) {
            binding.budgetCategories.setText(R.string.budget_categories_empty_title)
        } else {
            binding.budgetCategories.text =
                mBudgetCategories.mapNotNull { it.fullName }.joinToString(", ")
        }
    }

    private fun updateProjects() {
        if (mBudgetProjects.isEmpty()) {
            binding.budgetProjects.setText(R.string.budget_projects_any)
        } else {
            val projectNames = ArrayList<String>()
            if (mBudgetProjects.contains(null)) {
                projectNames.add(getString(R.string.budget_projects_empty))
            }
            projectNames.addAll(mBudgetProjects.mapNotNull { it?.name })
            binding.budgetProjects.text = projectNames.joinToString(", ")
        }
    }

    private fun updateAccounts() {
        if (mBudgetAccounts.isEmpty()) {
            binding.budgetAccounts.setText(R.string.budget_accounts_any)
        } else {
            binding.budgetAccounts.text = mBudgetAccounts.joinToString(", ") { it.name }
        }
    }

    private fun updateReceivers() {
        if (mBudgetReceivers.isEmpty()) {
            binding.budgetReceivers.setText(R.string.budget_receivers_any)
        } else {
            val receiverNames = arrayListOf<String>()
            if (mBudgetReceivers.contains(null)) {
                receiverNames.add(getString(R.string.budget_receivers_empty))
            }
            receiverNames.addAll(mBudgetReceivers.mapNotNull { it?.name })
            binding.budgetReceivers.text = receiverNames.joinToString(", ")
        }
    }

    private fun updateDateRange() {
        val dfs = DateFormatSymbols.getInstance(Locale.getDefault())
        var dateStart = mBudget?.startDate ?: 1
        var dateEnd = mBudget?.endDate ?: 31
        when {
            mBudget!!.type === BudgetType.Weekly -> {
                dateStart = min(max(1, dateStart), 7)
                dateEnd = min(max(1, dateEnd), 7)
                val firstDayOfWeek = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek
                val startWeekDayIndex = (dateStart - 1 + firstDayOfWeek - 1) % 7 + 1
                val endWeekDayIndex = (dateEnd - 1 + firstDayOfWeek - 1) % 7 + 1
                Log.d("budget", "weekdays=[${dfs.weekdays.joinToString(", ") { "\"$it\"" }}]")
                Log.d(
                    "budget",
                    "dateStart=$dateStart to $startWeekDayIndex; dateEnd=$dateEnd to $endWeekDayIndex"
                )
                binding.budgetDateRange.text = String.format(
                    Locale.getDefault(),
                    "%s - %s",
                    dfs.weekdays[startWeekDayIndex],
                    dfs.weekdays[endWeekDayIndex]
                )
            }

            mBudget!!.type === BudgetType.Monthly -> {
                dateStart = min(max(1, dateStart), 31)
                dateEnd = min(max(1, dateEnd), 31)
                binding.budgetDateRange.text =
                    String.format("%s - %s", dateStart.toString(), dateEnd.toString())
            }

            else -> { //if (mBudget.getType() == BudgetType.Yearly) {
                dateStart = min(max(1, dateStart), 12)
                dateEnd = min(max(1, dateEnd), 12)
                binding.budgetDateRange.text = String.format(
                    Locale.getDefault(),
                    "%s - %s",
                    dfs.months[dateStart - 1],
                    dfs.months[dateEnd - 1]
                )
            }
        }
    }

    private fun saveBudget() {
        if (mBudget!!.name.isBlank()) {
            binding.budgetName.error = getString(R.string.budget_name_empty)
            return
        } else {
            binding.budgetName.error = null
        }
        if (mBudgetCategories.isEmpty()) {
            Toast.makeText(
                context,
                R.string.budget_categories_empty_message,
                Toast.LENGTH_SHORT
            )
                .show()
            return
        }
        if (context == null) {
            return
        }
        var needsUpdate: Boolean
        if (mBudget!!.id.isEmpty()) {
            mDatabase.budgetDao.add(mBudget!!)
            for (category in mBudgetCategories) {
                val budgetCategory =
                    BudgetCategory(categoryId = category.id, budgetId = mBudget!!.id)
                mDatabase.budgetDao.add(budgetCategory)
            }
            for (account in mBudgetAccounts) {
                val budgetAccount = BudgetAccount(accountId = account.id, budgetId = mBudget!!.id)
                mDatabase.budgetDao.add(budgetAccount)
            }
            for (project in mBudgetProjects) {
                val budgetProject = BudgetProject()
                budgetProject.budgetId = mBudget!!.id
                if (project != null) {
                    budgetProject.projectId = project.id
                }
                mDatabase.budgetDao.add(budgetProject)
            }
            for (receiver in mBudgetReceivers) {
                val budgetReceiver = BudgetReceiver()
                budgetReceiver.budgetId = mBudget!!.id
                if (receiver != null) {
                    budgetReceiver.receiverId = receiver.id
                }
                mDatabase.budgetDao.add(budgetReceiver)
            }
            needsUpdate = true
        } else {
            val budget = mDatabase.budgetDao[mBudget!!.id]
            needsUpdate = budget!!.type !== mBudget!!.type
            mDatabase.budgetDao.update(mBudget!!)

            //Checking categoriesTree to remove
            var currentBudgetCategories: List<Category?> =
                mDatabase.budgetDao.getCategories(mBudget!!.id)
            for (category in currentBudgetCategories) {
                if (!mBudgetCategories.contains(category)) {
                    mDatabase.budgetDao.removeCategory(mBudget!!.id, category!!.id)
                    needsUpdate = true
                }
            }
            //Checking categoriesTree to add
            currentBudgetCategories = mDatabase.budgetDao.getCategories(mBudget!!.id)
            for (category in mBudgetCategories) {
                if (!currentBudgetCategories.contains(category)) {
                    val budgetCategory =
                        BudgetCategory(categoryId = category.id, budgetId = mBudget!!.id)
                    mDatabase.budgetDao.add(budgetCategory)
                    needsUpdate = true
                }
            }

            //Checking accounts to remove
            val currentBudgetAccounts: List<Account?> =
                mDatabase.budgetDao.getAccounts(mBudget!!.id)
            for (account in currentBudgetAccounts) {
                if (!mBudgetAccounts.contains(account)) {
                    mDatabase.budgetDao.removeAccount(mBudget!!.id, account!!.id)
                    needsUpdate = true
                }
            }
            //Checking accounts to add
            for (account in mBudgetAccounts) {
                if (!currentBudgetAccounts.contains(account)) {
                    val budgetAccount =
                        BudgetAccount(accountId = account.id, budgetId = mBudget!!.id)
                    mDatabase.budgetDao.add(budgetAccount)
                    needsUpdate = true
                }
            }

            //Checking projects to remove
            val currentBudgetProjects =
                mDatabase.budgetDao.getProjects(mBudget!!.id).toMutableList()
            if (mDatabase.budgetDao.hasNullProject(mBudget!!.id)) {
                currentBudgetProjects.add(null)
            }
            for (project in currentBudgetProjects) {
                if (!mBudgetProjects.contains(project)) {
                    if (project != null) {
                        mDatabase.budgetDao.removeProject(mBudget!!.id, project.id)
                    } else {
                        mDatabase.budgetDao.removeEmptyProject(mBudget!!.id)
                    }
                    needsUpdate = true
                }
            }
            //Checking projects to add
            for (project in mBudgetProjects) {
                if (!currentBudgetProjects.contains(project)) {
                    if (project != null) {
                        val budgetProject =
                            BudgetProject(projectId = project.id, budgetId = mBudget!!.id)
                        mDatabase.budgetDao.add(budgetProject)
                    } else {
                        mDatabase.budgetDao.add(BudgetProject(budgetId = mBudget!!.id))
                    }
                    needsUpdate = true
                }
            }

            //Checking receivers to remove
            val currentBudgetReceivers =
                mDatabase.budgetDao.getReceivers(mBudget!!.id).toMutableList()
            if (mDatabase.budgetDao.hasNullReceiver(mBudget!!.id)) {
                currentBudgetReceivers.add(null)
            }
            for (receiver in currentBudgetReceivers) {
                if (!mBudgetReceivers.contains(receiver)) {
                    if (receiver != null) {
                        mDatabase.budgetDao.removeReceiver(mBudget!!.id, receiver.id)
                    } else {
                        mDatabase.budgetDao.removeEmptyReceiver(mBudget!!.id)
                    }
                    needsUpdate = true
                }
            }
            //Checking receivers to add
            for (receiver in mBudgetReceivers) {
                if (!currentBudgetReceivers.contains(receiver)) {
                    if (receiver != null) {
                        val budgetReceiver = BudgetReceiver(receiver.id, mBudget!!.id)
                        mDatabase.budgetDao.add(budgetReceiver)
                    } else {
                        mDatabase.budgetDao.add(BudgetReceiver(budgetId = mBudget!!.id))
                    }
                    needsUpdate = true
                }
            }
        }
        if (needsUpdate) {
            mBudget!!.balance = BudgetBalanceHelper.getBudgetBalance(mBudget!!, mDatabase)
            mBudget!!.lastUpdate = Calendar.getInstance(Locale.getDefault()).time
            mDatabase.budgetDao.update(mBudget!!)
        }
        GlobalBus.post(DataChangeNotification("Budget", mBudget))

        activity?.onBackPressedDispatcher?.onBackPressed()
    }

    companion object {
        private const val ARG_BUDGET_ID = "BUDGET_ID"
        private const val FIELD_NAME = "NAME"
        private const val FIELD_TYPE = "TYPE"
        private const val FIELD_LIMIT = "LIMIT"
        private const val FIELD_CATEGORIES = "CATEGORIES"
        private const val FIELD_PROJECTS = "PROJECTS"
        private const val FIELD_RECEIVERS = "RECEIVERS"
        private const val FIELD_ACCOUNTS = "ACCOUNTS"

        fun newInstance(budgetId: UUID): BudgetFragment =
            BudgetFragment().apply {
                arguments = Bundle().apply { putUUID(ARG_BUDGET_ID, budgetId) }
            }
    }
}
