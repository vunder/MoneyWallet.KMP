package ru.alexeystarchikov.moneywallet.Budgets

import android.os.Bundle
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.widget.AdapterView.OnItemSelectedListener
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.Unbinder
import com.google.android.material.textfield.TextInputEditText
import io.apptik.widget.multiselectspinner.BaseMultiSelectSpinner
import io.apptik.widget.multiselectspinner.MultiSelectSpinner
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.Disposable
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetDateRangeDialogFragment
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Dialogs.BudgetReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.text.DateFormatSymbols
import java.util.*
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

class BudgetFragment : Fragment() {
    private var mBudget: Budget? = null
    private var mCurrency: Currency? = null
    private var mBudgetCategories: MutableList<Category> = ArrayList()
    private var mBudgetProjects: MutableList<Project?> = ArrayList()
    private var mBudgetAccounts: MutableList<Account> = ArrayList()
    private var mBudgetReceivers: MutableList<Receiver?> = ArrayList()

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        val budgetId = arguments?.getInt(ARG_BUDGET_ID, 0) ?: 0
        activity?.setTitle(if (budgetId > 0) R.string.budget_edit_title else R.string.budget_create_title)
        if (context != null) {
            mBudget = if (budgetId > 0) mDatabase.budgetDao[budgetId] else Budget()
            mCurrency = mDatabase.currencyDao.mainCurrency
            val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
            mCurrency!!.setPreserveDecimals(preserveDecimals)
            if (budgetId > 0) {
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
            mCurrency = Currency()
        }
        if (savedInstanceState != null) {
            mBudget!!.name = savedInstanceState.getString(FIELD_NAME, "")
            mBudget!!.type = BudgetTypeTypeConverter.toEnum(savedInstanceState.getInt(FIELD_TYPE))
            mBudget!!.limit = (savedInstanceState.getSerializable(FIELD_LIMIT) as BigDecimal?)!!
            if (context != null) {
                //Categories
                var ids = savedInstanceState.getString(FIELD_CATEGORIES, "").split(Pattern.quote(",").toRegex()).toTypedArray()
                mBudgetCategories.clear()
                for (stringId in ids) {
                    try {
                        val id = stringId.toInt()
                        mBudgetCategories.add(mDatabase.categoryDao[id]!!)
                    } catch (ignored: NumberFormatException) {
                    }
                }
                //Projects
                ids = savedInstanceState.getString(FIELD_PROJECTS, "").split(Pattern.quote(",").toRegex()).toTypedArray()
                mBudgetProjects.clear()
                for (stringId in ids) {
                    if (stringId != "null") {
                        try {
                            val id = stringId.toInt()
                            mBudgetProjects.add(mDatabase.projectDao[id])
                        } catch (ignored: NumberFormatException) {
                        }
                    } else {
                        mBudgetProjects.add(null)
                    }
                }
                //Accounts
                ids = savedInstanceState.getString(FIELD_ACCOUNTS, "").split(Pattern.quote(",").toRegex()).toTypedArray()
                mBudgetAccounts.clear()
                for (stringId in ids) {
                    try {
                        val id = stringId.toInt()
                        mBudgetAccounts.add(mDatabase.accountDao[id]!!)
                    } catch (ignored: NumberFormatException) {
                    }
                }
                //Receivers
                ids = savedInstanceState.getString(FIELD_RECEIVERS, "").split(Pattern.quote(",").toRegex()).toTypedArray()
                mBudgetReceivers.clear()
                for (stringId in ids) {
                    if (stringId != "null") {
                        try {
                            val id = stringId.toInt()
                            mBudgetReceivers.add(mDatabase.receiverDao[id])
                        } catch (ignored: NumberFormatException) {
                        }
                    } else {
                        mBudgetReceivers.add(null)
                    }
                }
            }
        }
    }

    private var mDisposable: Disposable? = null
    private var unbinder: Unbinder? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        setHasOptionsMenu(true)
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_budget, container, false)
        unbinder = ButterKnife.bind(this, view)
        nameInput.setText(mBudget!!.name)
        mDisposable = RxTextView.textChanges(nameInput)
                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe { text: String? ->
                    mBudget!!.name = text!!
                    nameInput.error = null
                }
        val typeSpinner = view.findViewById<Spinner>(R.id.budget_type)
        if (context != null) {
            val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, arrayOf(
                    getString(R.string.budget_type_weekly),
                    getString(R.string.budget_type_monthly),
                    getString(R.string.budget_type_yearly)
            ))
            typeSpinner.adapter = adapter
        }
        typeSpinner.setSelection(BudgetTypeTypeConverter.toInt(mBudget!!.type))
        typeSpinner.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(adapterView: AdapterView<*>?, view: View, position: Int, id: Long) {
                val type = BudgetTypeTypeConverter.toEnum(position)
                if (mBudget!!.type !== type) {
                    mBudget!!.type = BudgetTypeTypeConverter.toEnum(position)
                    updateDateRange(getView())
                }
            }

            override fun onNothingSelected(adapterView: AdapterView<*>?) {}
        }
        val limitButton = view.findViewById<Button>(R.id.budget_limit)
        updateLimitText()
        limitButton.setOnClickListener {
            val dialog = AmountDialogFragment.newInstance(mBudget!!.limit, mCurrency!!, true)
            dialog.setAmountDialogListener(object : AmountDialogFragment.AmountDialogListener {
                override fun onAmountInput(amount: BigDecimal) {
                    mBudget!!.limit = amount
                    updateLimitText()
                }
            })
            if (activity != null) {
                dialog.show(requireActivity().supportFragmentManager, "BudgetLimitEditDialog")
            }
        }
        if (context != null) {
            //Categories
            val categoriesAdapter = ArrayAdapter<String>(
                    requireContext(),
                    android.R.layout.simple_list_item_multiple_choice
            )
            val categoryList = mDatabase.categoryDao.all()
            for ((_, _, _, _, fullName) in categoryList) {
                categoriesAdapter.add(fullName)
            }
            val categoriesSpinner: MultiSelectSpinner = view.findViewById(R.id.budget_categories)
            categoriesSpinner.listAdapter = categoriesAdapter
            for (i in categoryList.indices) {
                if (mBudgetCategories.contains(categoryList[i])) {
                    categoriesSpinner.selectItem<BaseMultiSelectSpinner>(i, true)
                }
            }
            categoriesSpinner.setListener<BaseMultiSelectSpinner> { selected: BooleanArray? ->
                if (selected != null) {
                    val categories = mDatabase.categoryDao.all()
                    mBudgetCategories.clear()
                    for (i in selected.indices) {
                        if (selected[i]) {
                            mBudgetCategories.add(categories[i])
                        }
                    }
                }
            }
            //Projects
            val projectsButton = view.findViewById<Button>(R.id.budget_projects)
            updateProjects(view)
            projectsButton.setOnClickListener {
                val fragment = BudgetProjectSelectionDialogFragment.newInstance(mBudgetProjects)
                fragment.setOnBudgetProjectSelectionDialogListener { projects: List<Project?>? ->
                    if (projects != null) {
                        mBudgetProjects.clear()
                        mBudgetProjects.addAll(projects)
                    }
                    updateProjects(getView())
                }
                fragment.show(requireActivity().supportFragmentManager, "BudgetProjectsSelectionDialog")
            }
            //Accounts
            val accountsAdapter = ArrayAdapter<String>(
                    requireContext(),
                    android.R.layout.simple_list_item_multiple_choice
            )
            val accountList = mDatabase.accountDao.all()
            for ((_, name) in accountList) {
                accountsAdapter.add(name)
            }
            val accountsSpinner: MultiSelectSpinner = view.findViewById(R.id.budget_accounts)
            accountsSpinner.listAdapter = accountsAdapter
            for (i in accountList.indices) {
                if (mBudgetAccounts.contains(accountList[i])) {
                    accountsSpinner.selectItem<BaseMultiSelectSpinner>(i, true)
                }
            }
            accountsSpinner.setListener<BaseMultiSelectSpinner> { selected: BooleanArray? ->
                if (selected != null) {
                    val accounts = mDatabase.accountDao.all()
                    mBudgetAccounts.clear()
                    for (i in selected.indices) {
                        if (selected[i]) {
                            mBudgetAccounts.add(accounts[i])
                        }
                    }
                }
            }
            //Receivers
            val receiversButton = view.findViewById<Button>(R.id.budget_receivers)
            updateReceivers(view)
            receiversButton.setOnClickListener {
                val fragment = BudgetReceiverSelectionDialogFragment.newInstance(mBudgetReceivers)
                fragment.setOnBudgetReceiverSelectionDialogListener { receivers: List<Receiver?>? ->
                    if (receivers != null) {
                        mBudgetReceivers.clear()
                        mBudgetReceivers.addAll(receivers)
                    }
                    updateReceivers(getView())
                }
                fragment.show(requireActivity().supportFragmentManager, "BudgetReceiversSelectionDialog")
            }
        }
        //Date range
        val dateRangeButton = view.findViewById<Button>(R.id.budget_date_range)
        dateRangeButton.setOnClickListener {
            val fragment = BudgetDateRangeDialogFragment.newInstance(mBudget!!.type,
                    mBudget!!.startDate, mBudget!!.endDate)
            fragment.setOnSelectListener { dateStart: Int, dateEnd: Int ->
                mBudget!!.startDate = dateStart
                mBudget!!.endDate = dateEnd
                updateDateRange(getView())
            }
            fragment.show(requireActivity().supportFragmentManager, "BudgetDateRangeSelectionDialog")
        }
        updateDateRange(view)
        view.findViewById<View>(R.id.budget_save).setOnClickListener { saveBudget() }
        return view
    }

    override fun onDestroyView() {
        unbinder?.unbind()
        super.onDestroyView()
    }

    override fun onDestroy() {
        super.onDestroy()
        mDisposable?.dispose()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(FIELD_NAME, mBudget!!.name)
        outState.putInt(FIELD_TYPE, BudgetTypeTypeConverter.toInt(mBudget!!.type))
        outState.putSerializable(FIELD_LIMIT, mBudget!!.limit)
        //Categories
        var ids = arrayOfNulls<String>(mBudgetCategories.size)
        for (i in mBudgetCategories.indices) {
            ids[i] = mBudgetCategories[i].id.toString()
        }
        outState.putString(FIELD_CATEGORIES, TextUtils.join(",", ids))
        //Projects
        ids = arrayOfNulls(mBudgetProjects.size)
        for (i in mBudgetProjects.indices) {
            ids[i] = if (mBudgetProjects[i] != null) mBudgetProjects[i]!!.id.toString() else "null"
        }
        outState.putString(FIELD_PROJECTS, TextUtils.join(",", ids))
        //Accounts
        ids = arrayOfNulls(mBudgetAccounts.size)
        for (i in mBudgetAccounts.indices) {
            ids[i] = mBudgetAccounts[i].id.toString()
        }
        outState.putString(FIELD_ACCOUNTS, TextUtils.join(",", ids))
        //Receivers
        ids = arrayOfNulls(mBudgetReceivers.size)
        for (i in mBudgetReceivers.indices) {
            ids[i] = if (mBudgetReceivers[i] != null) mBudgetReceivers[i]!!.id.toString() else "null"
        }
        outState.putString(FIELD_RECEIVERS, TextUtils.join(",", ids))
    }

    @BindView(R.id.budget_limit)
    lateinit var budgetLimitButton: Button

    @BindView(R.id.budget_projects)
    lateinit var projectsButton: Button

    @BindView(R.id.budget_receivers)
    lateinit var receiversButton: Button

    @BindView(R.id.budget_date_range)
    lateinit var dateRangeButton: Button

    @BindView(R.id.budget_name)
    lateinit var nameInput: TextInputEditText

    private fun updateLimitText() {
        if (mCurrency != null) {
            budgetLimitButton.text = mCurrency!!.amountToText(mBudget!!.limit)
        }
    }

    private fun updateProjects(view: View?) {
        if (view == null) return
        if (mBudgetProjects.isEmpty()) {
            projectsButton.setText(R.string.budget_projects_any)
        } else {
            val projectNames = arrayOfNulls<String>(mBudgetProjects.size)
            var index = 0
            if (mBudgetProjects.contains(null)) {
                projectNames[index++] = getString(R.string.budget_projects_empty)
            }
            for (project in mBudgetProjects) {
                if (project != null) {
                    projectNames[index++] = project.name
                }
            }
            projectsButton.text = TextUtils.join(", ", projectNames)
        }
    }

    private fun updateReceivers(view: View?) {
        if (view == null) return
        if (mBudgetReceivers.isEmpty()) {
            receiversButton.setText(R.string.budget_receivers_any)
        } else {
            val receiverNames = arrayOfNulls<String>(mBudgetReceivers.size)
            var index = 0
            if (mBudgetReceivers.contains(null)) {
                receiverNames[index++] = getString(R.string.budget_receivers_empty)
            }
            for (receiver in mBudgetReceivers) {
                if (receiver != null) {
                    receiverNames[index++] = receiver.name
                }
            }
            receiversButton.text = TextUtils.join(", ", receiverNames)
        }
    }

    private fun updateDateRange(view: View?) {
        if (view == null) return
        val dfs = DateFormatSymbols.getInstance(Locale.getDefault())
        var dateStart = if (mBudget!!.startDate != null) mBudget!!.startDate!! else 1
        var dateEnd = if (mBudget!!.endDate != null) mBudget!!.endDate!! else 31
        when {
            mBudget!!.type === BudgetType.Weekly -> {
                dateStart = min(max(1, dateStart), 7)
                dateEnd = min(max(1, dateEnd), 7)
                dateRangeButton.text = String.format(
                        Locale.getDefault(),
                        "%s - %s",
                        dfs.weekdays[(dateStart + 1) % 7],
                        dfs.weekdays[(dateEnd + 1) % 7])
            }
            mBudget!!.type === BudgetType.Monthly -> {
                dateStart = min(max(1, dateStart), 31)
                dateEnd = min(max(1, dateEnd), 31)
                dateRangeButton.text = String.format("%s - %s", dateStart.toString(), dateEnd.toString())
            }
            else -> { //if (mBudget.getType() == BudgetType.Yearly) {
                dateStart = min(max(1, dateStart), 12)
                dateEnd = min(max(1, dateEnd), 12)
                dateRangeButton.text = String.format(
                        Locale.getDefault(),
                        "%s - %s",
                        dfs.months[dateStart - 1],
                        dfs.months[dateEnd - 1])
            }
        }
    }

    private fun saveBudget() {
        if (view == null) {
            return
        }
        if (mBudget!!.name.isBlank()) {
            nameInput.error = getString(R.string.budget_name_empty)
            return
        } else {
            nameInput.error = null
        }
        if (mBudgetCategories.isEmpty()) {
            Toast.makeText(context, R.string.budget_categories_empty_message, Toast.LENGTH_SHORT).show()
            return
        }
        if (context == null) {
            return
        }
        var needsUpdate: Boolean
        if (mBudget!!.id == 0) {
            mBudget!!.id = mDatabase.budgetDao.add(mBudget!!).toInt()
            for (category in mBudgetCategories) {
                val budgetCategory = BudgetCategory(category.id, mBudget!!.id)
                mDatabase.budgetDao.add(budgetCategory)
            }
            for (account in mBudgetAccounts) {
                val budgetAccount = BudgetAccount(account.id, mBudget!!.id)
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
            var currentBudgetCategories: List<Category?> = mDatabase.budgetDao.getCategories(mBudget!!.id)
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
                    val budgetCategory = BudgetCategory(category.id, mBudget!!.id)
                    mDatabase.budgetDao.add(budgetCategory)
                    needsUpdate = true
                }
            }

            //Checking accounts to remove
            val currentBudgetAccounts: List<Account?> = mDatabase.budgetDao.getAccounts(mBudget!!.id)
            for (account in currentBudgetAccounts) {
                if (!mBudgetAccounts.contains(account)) {
                    mDatabase.budgetDao.removeAccount(mBudget!!.id, account!!.id)
                    needsUpdate = true
                }
            }
            //Checking accounts to add
            for (account in mBudgetAccounts) {
                if (!currentBudgetAccounts.contains(account)) {
                    val budgetAccount = BudgetAccount(account.id, mBudget!!.id)
                    mDatabase.budgetDao.add(budgetAccount)
                    needsUpdate = true
                }
            }

            //Checking projects to remove
            val currentBudgetProjects = mDatabase.budgetDao.getProjects(mBudget!!.id)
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
                        val budgetProject = BudgetProject(project.id, mBudget!!.id)
                        mDatabase.budgetDao.add(budgetProject)
                    } else {
                        mDatabase.budgetDao.addEmptyProject(mBudget!!.id)
                    }
                    needsUpdate = true
                }
            }

            //Checking receivers to remove
            val currentBudgetReceivers = mDatabase.budgetDao.getReceivers(mBudget!!.id)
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
                        mDatabase.budgetDao.addEmptyReceiver(mBudget!!.id)
                    }
                    needsUpdate = true
                }
            }
        }
        if (needsUpdate) {
            mBudget!!.balance = BudgetBalanceHelper.getBudgetBalance(mBudget, mDatabase)
            mBudget!!.lastUpdate = Calendar.getInstance(Locale.getDefault()).time
            mDatabase.budgetDao.update(mBudget!!)
        }

        activity?.onBackPressed()
    }

    companion object {
        private const val ARG_BUDGET_ID = "BUDGET_ID"
        fun newInstance(budgetId: Int): BudgetFragment {
            val args = Bundle()
            args.putInt(ARG_BUDGET_ID, budgetId)
            val fragment = BudgetFragment()
            fragment.arguments = args
            return fragment
        }

        private const val FIELD_NAME = "NAME"
        private const val FIELD_TYPE = "TYPE"
        private const val FIELD_LIMIT = "LIMIT"
        private const val FIELD_CATEGORIES = "CATEGORIES"
        private const val FIELD_PROJECTS = "PROJECTS"
        private const val FIELD_RECEIVERS = "RECEIVERS"
        private const val FIELD_ACCOUNTS = "ACCOUNTS"
    }
}