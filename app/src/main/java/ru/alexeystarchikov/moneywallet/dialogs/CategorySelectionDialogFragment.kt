package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.map
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.disposables.CompositeDisposable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.databinding.DialogCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper.getFullName
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class CategorySelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var categorySelectionDialogListener: CategorySelectionDialogListener? = null
    private val mCompositeDisposable = CompositeDisposable()
    private lateinit var adapter: CategoryAdapter
    private lateinit var frequentAdapter: FrequentCategoryAdapter

    interface CategorySelectionDialogListener {
        fun onCategorySelected(category: Category?)
        fun onAccountSelected(account: Account?)
    }

    fun setOnCategorySelectionDialogListener(listener: CategorySelectionDialogListener?) {
        categorySelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val inflater = LayoutInflater.from(context)
        val binding = DialogCategorySelectionBinding.inflate(inflater)
        setupDialog(binding, savedInstanceState ?: requireArguments())
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .create()
    }

    private fun setupDialog(binding: DialogCategorySelectionBinding, bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        adapter = CategoryAdapter()
        frequentAdapter = FrequentCategoryAdapter()
        binding.recyclerView.adapter = ConcatAdapter(frequentAdapter, adapter)
        if (context != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            val topFrequentCategories = database.categoryDao.topFrequentCategories
            frequentAdapter.setCategories(topFrequentCategories)
            database
                .categoryDao
                .all
                .observe(this, { categories: List<Category> ->
                    adapter.setCategories(categories, "")
                    var categoryId = 0
                    if (bundle.containsKey(ARG_CATEGORY_ID)) {
                        categoryId = bundle.getInt(ARG_CATEGORY_ID)
                    } else if (!bundle.containsKey(ARG_ACCOUNT_ID) && preferences.contains("last_used_category_id")) {
                        categoryId = preferences.getInt("last_used_category_id", 0)
                    }
                    if (categoryId > 0) {
                        //If category in top frequent list then no scroll
                        var needToScroll = true
                        for ((id) in topFrequentCategories) {
                            if (id == categoryId) {
                                needToScroll = false
                                break
                            }
                        }
                        if (needToScroll) for (i in categories.indices) {
                            if (categories[i].id == categoryId) {
                                (binding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                                    i + topFrequentCategories.size,
                                    20
                                )
                                break
                            }
                        }
                    }
                    if (bundle.getBoolean(ARG_SHOW_ACCOUNTS, false)) {
                        val finalCategoryId = categoryId
                        database
                            .accountDao
                            .all
                            .map { it.toMutableList() }
                            .observe(this, { accounts ->
                                if (accounts != null) {
                                    PreferencesHelper.reorderAccountList(accounts, context)
                                    adapter.setAccounts(accounts, database.currencyDao.all)
                                    if (finalCategoryId == 0) {
                                        var accountId = 0
                                        if (bundle.containsKey(ARG_ACCOUNT_ID)) {
                                            accountId = bundle.getInt(ARG_ACCOUNT_ID)
                                        } else if (preferences.contains("last_used_transfer_account_id")) {
                                            accountId = preferences.getInt(
                                                "last_used_transfer_account_id",
                                                0
                                            )
                                        }
                                        if (accountId > 0) {
                                            for (i in accounts.indices) {
                                                if (accounts[i].id == accountId) {
                                                    (binding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                                                        topFrequentCategories.size + categories.size + i,
                                                        20
                                                    )
                                                    break
                                                }
                                            }
                                        }
                                    }
                                }
                            })
                    }
                })
            lifecycleScope.launchWhenStarted {
                binding.searchView.queryTextChangeFlow(this)
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .collectLatest { searchText -> queryCategories(searchText) }
            }
            if (preferences.getBoolean("activate_category_search", false)) {
                binding.searchView.isIconified = false
            }
        }
        binding.toolbar.inflateMenu(R.menu.menu_category_selection)
        val addMenuItem = binding.toolbar.menu.findItem(R.id.category_add)
        addMenuItem.setOnMenuItemClickListener {
            mCompositeDisposable.add(
                CategoryDialogFragment.edit(parentFragmentManager, 0)
                    .subscribe { category: Category? ->
                        category?.let { setSelectedCategory(it) }
                    })
            true
        }
    }

    override fun onDestroyView() {
        mCompositeDisposable.dispose()
        super.onDestroyView()
    }

    private fun queryCategories(searchText: String) {
        if (searchText.isBlank()) {
            val topFrequentCategories = database.categoryDao.topFrequentCategories
            frequentAdapter.setCategories(topFrequentCategories)
        } else {
            frequentAdapter.setCategories(null)
        }
        if (context != null) {
            database
                    .categoryDao
                    .all
                    .observe(this, { categories: List<Category> ->
                        adapter.setCategories(categories, searchText)
                        if (arguments?.getBoolean(ARG_SHOW_ACCOUNTS, false) == true) {
                            database
                                    .accountDao
                                    .all
                                    .map { it.toMutableList() }
                                    .observe(this, { accounts ->
                                        PreferencesHelper.reorderAccountList(accounts, context)
                                        var i = 0
                                        val text = searchText.lowercase(Locale.getDefault())
                                        while (i < accounts.size) {
                                            if (!accounts[i].name.lowercase(Locale.getDefault()).contains(text)) {
                                                accounts.removeAt(i)
                                            } else {
                                                ++i
                                            }
                                        }
                                        adapter.setAccounts(accounts, database.currencyDao.all)
                                    })
                        }
                    })
        }
    }

    private fun setSelectedCategory(category: Category?) {
        if (category != null && context != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            preferences.edit()
                .putInt("last_used_category_id", category.id)
                .remove("last_used_transfer_account_id")
                .apply()
        }
        if (categorySelectionDialogListener != null) {
            categorySelectionDialogListener!!.onCategorySelected(category)
            dismiss()
        }
    }

    private fun setSelectedAccount(account: Account?) {
        if (account != null && context != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            preferences.edit()
                .remove("last_used_category_id")
                .putInt("last_used_transfer_account_id", account.id)
                .apply()
        }
        if (categorySelectionDialogListener != null) {
            categorySelectionDialogListener!!.onAccountSelected(account)
            dismiss()
        }
    }

    private inner class CategoryHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_simple_category,
                parent,
                false
            )
        ), View.OnClickListener {
        private val mNameTextView: TextView
        private val mTypeTextView: TextView
        private var mCategory: Category? = null
        fun bind(category: Category?, level: Int) {
            mCategory = category
            mNameTextView.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                mCategory!!.name
            )
            if (context != null) {
                if (mCategory!!.isIncome) {
                    mTypeTextView.setText(R.string.category_type_income_short)
                    mTypeTextView.setTextColor(
                        ContextCompat.getColor(
                            context!!,
                            android.R.color.holo_green_dark
                        )
                    )
                } else {
                    mTypeTextView.setText(R.string.category_type_expense_short)
                    mTypeTextView.setTextColor(
                        ContextCompat.getColor(
                            context!!,
                            android.R.color.holo_red_light
                        )
                    )
                }
            }
        }

        override fun onClick(view: View) {
            setSelectedCategory(mCategory)
        }

        init {
            itemView.setOnClickListener(this)
            mNameTextView = itemView.findViewById(R.id.category_name)
            mTypeTextView = itemView.findViewById(R.id.category_type)
        }
    }

    private inner class AccountHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_simple_account, parent, false)),
        View.OnClickListener {
        private val mNameTextView: TextView
        private val mBalanceTextView: TextView
        private var mAccount: Account? = null

        fun bind(account: Account?, currency: Currency?) {
            mAccount = account
            mNameTextView.text =
                String.format(getString(R.string.category_transfer), mAccount!!.name)
            if (mAccount!!.balance == null) {
                mAccount!!.balance = database.accountDao.getBalance(mAccount!!.id)
                database.accountDao.update(mAccount!!)
            }
            mBalanceTextView.text = currency!!.amountToText(mAccount!!.balance)
            if (mAccount!!.balance!! < BigDecimal.ZERO) {
                mBalanceTextView.setTextColor(
                    ContextCompat.getColor(
                        itemView.context,
                        R.color.accountNegativeBalance
                    )
                )
            } else {
                mBalanceTextView.setTextColor(
                    ContextCompat.getColor(
                        itemView.context,
                        R.color.accountPositiveBalance
                    )
                )
            }
        }

        override fun onClick(view: View) {
            setSelectedAccount(mAccount)
        }

        init {
            itemView.setOnClickListener(this)
            mNameTextView = itemView.findViewById(R.id.account_simple_name)
            mBalanceTextView = itemView.findViewById(R.id.account_simple_balance)
        }
    }

    internal class CategoryItem(
        var Category: Category?,
        var Level: Int,
        var Subcategories: List<Category>?,
        var Account: Account? = null,
        var Currency: Currency? = null
    ) {
        constructor(account: Account, currency: Currency?) : this(null, 0, null, account, currency)
    }

    private inner class CategoryAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val mCategories = ArrayList<CategoryItem>()
        override fun getItemCount(): Int {
            return mCategories.size
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val category = mCategories[position]
            if (category.Category != null) {
                (holder as CategoryHolder).bind(category.Category, category.Level)
            } else if (category.Account != null) {
                (holder as AccountHolder).bind(category.Account, category.Currency)
            }
        }

        override fun getItemViewType(position: Int): Int {
            return if (mCategories[position].Account != null) 1 else 0
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutInflater = LayoutInflater.from(context)
            return if (viewType == 1) AccountHolder(layoutInflater, parent) else CategoryHolder(
                layoutInflater,
                parent
            )
        }

        fun setCategories(categories: List<Category>, filter: String) {
            var filterValue = filter
            while (mCategories.size > 0 && mCategories[0].Category != null) {
                mCategories.removeAt(0)
            }
            val sorted =
                categories.sortedWith(compareBy<Category> { if (it.isIncome) 0 else 1 }.thenBy {
                    if (!it.fullName.isNullOrBlank()) it.fullName else getFullName(
                        it,
                        categories
                    )
                })
            val result: MutableList<CategoryItem> = ArrayList()
            for (category in sorted) {
                if (category.parentId == null) {
                    fillCategories(result, category, 0, categories)
                }
            }
            var index = 0
            if (filterValue.isNotEmpty()) {
                filterValue = filterValue.lowercase(Locale.getDefault())
            }
            for (i in result.indices) {
                val has = categoryHasText(result[i], filterValue, result)
                if (has) {
                    mCategories.add(index++, result[i])
                }
            }
            notifyDataSetChanged()
        }

        private fun categoryHasText(item: CategoryItem, filter: String, allItems: List<CategoryItem>): Boolean {
            var result = hasFilter(filter, item.Category!!.name.lowercase(Locale.getDefault()))
            if (!result) {
                val subs = item.Subcategories
                for (i in subs!!.indices) {
                    val (id) = subs[i]
                    var ci: CategoryItem? = null
                    for (j in allItems.indices) {
                        if (allItems[j].Category!!.id == id) {
                            ci = allItems[j]
                            break
                        }
                    }
                    if (ci != null) {
                        result = categoryHasText(ci, filter, allItems)
                    }
                    if (result) break
                }
            }
            return result
        }

        private fun hasFilter(pattern: String, name: String): Boolean {
            val filters = pattern.split(" ").toTypedArray()
            if (filters.size > 2) {
                for (filter in filters) {
                    if (name.contains(filter)) {
                        return true
                    }
                }
            } else if (filters.isNotEmpty()) {
                return name.contains(filters[0])
            }
            return false
        }

        private fun fillCategories(
            result: MutableList<CategoryItem>,
            item: Category,
            level: Int,
            categories: List<Category>?
        ) {
            if (level > MAX_PARENT_LEVEL) {
                return
            }
            val subs: MutableList<Category> = ArrayList()
            result.add(CategoryItem(item, level, subs))
            for (subItem in categories!!) {
                if (subItem.parentId != null && subItem.parentId == item.id) {
                    subs.add(subItem)
                    fillCategories(result, subItem, level + 1, categories)
                }
            }
        }

        fun setAccounts(accounts: List<Account>, currencies: List<Currency>) {
            val preserveDecimals = PreferencesHelper.getPreserveDecimals(requireContext())
            currencies.forEach { it.setPreserveDecimals(preserveDecimals) }
            while (mCategories.size > 0 && mCategories[mCategories.size - 1].Account != null) {
                mCategories.removeAt(mCategories.size - 1)
            }
            val shift = mCategories.size
            val currencyHashtable: Dictionary<Int, Currency?> = Hashtable()
            for (i in accounts.indices) {
                var currency = currencyHashtable[accounts[i].currencyId]
                if (currency == null) {
                    for (j in currencies.indices) {
                        if (currencies[j].id == accounts[i].currencyId) {
                            currency = currencies[j]
                            currencyHashtable.put(currency.id, currency)
                            break
                        }
                    }
                }
                mCategories.add(i + shift, CategoryItem(accounts[i], currency))
            }
            notifyDataSetChanged()
        }
    }

    private inner class TopCategoryHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_simple_category,
                parent,
                false
            )
        ), View.OnClickListener {
        private val mNameTextView: TextView
        private val mTypeTextView: TextView
        private var mCategory: Category? = null
        private val nameBold: Float
        private val typeBold: Float
        fun bind(category: Category?) {
            mCategory = category
            mNameTextView.text = mCategory!!.name
            if (context != null) {
                if (mCategory!!.isIncome) {
                    mTypeTextView.setText(R.string.category_type_income_short)
                    mTypeTextView.setTextColor(
                        ContextCompat.getColor(
                            context!!,
                            android.R.color.holo_green_dark
                        )
                    )
                } else {
                    mTypeTextView.setText(R.string.category_type_expense_short)
                    mTypeTextView.setTextColor(
                        ContextCompat.getColor(
                            context!!,
                            android.R.color.holo_red_light
                        )
                    )
                }
            }
            mNameTextView.textSize = nameBold
            mNameTextView.setTypeface(null, Typeface.BOLD)
            mTypeTextView.textSize = typeBold
            mTypeTextView.setTypeface(null, Typeface.BOLD)
        }

        override fun onClick(view: View) {
            setSelectedCategory(mCategory)
        }

        init {
            itemView.setOnClickListener(this)
            mNameTextView = itemView.findViewById(R.id.category_name)
            mTypeTextView = itemView.findViewById(R.id.category_type)
            nameBold = mNameTextView.textSize / resources.displayMetrics.density * 1.2f
            typeBold = mTypeTextView.textSize / resources.displayMetrics.density * 1.2f
        }
    }

    private inner class FrequentCategoryAdapter : RecyclerView.Adapter<TopCategoryHolder>() {
        private val mCategories = ArrayList<Category>()
        override fun getItemCount(): Int {
            return mCategories.size
        }

        override fun onBindViewHolder(holder: TopCategoryHolder, position: Int) {
            val category = mCategories[position]
            holder.bind(category)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TopCategoryHolder {
            val layoutInflater = LayoutInflater.from(context)
            return TopCategoryHolder(layoutInflater, parent)
        }

        fun setCategories(categories: List<Category>?) {
            mCategories.clear()
            if (categories != null) mCategories.addAll(categories)
            notifyDataSetChanged()
        }
    }

    companion object {
        private val ARG_CATEGORY_ID =
            CategorySelectionDialogFragment::class.java.name + ".CATEGORY_ID"
        private val ARG_ACCOUNT_ID =
            CategorySelectionDialogFragment::class.java.name + ".ACCOUNT_ID"
        private val ARG_SHOW_ACCOUNTS =
            CategorySelectionDialogFragment::class.java.name + ".SHOW_ACCOUNTS"
        private const val MAX_PARENT_LEVEL = 128
        fun newInstance(
            category: Category?,
            account: Account?,
            showAccounts: Boolean
        ): CategorySelectionDialogFragment {
            return newInstance(
                category?.id,
                account?.id,
                showAccounts
            )
        }

        fun newInstance(
            categoryId: Int?,
            accountId: Int? = null,
            showAccounts: Boolean = false
        ): CategorySelectionDialogFragment {
            val fragment = CategorySelectionDialogFragment()
            val args = Bundle()
            if (categoryId != null && categoryId > 0) {
                args.putInt(ARG_CATEGORY_ID, categoryId)
            } else if (accountId != null && accountId > 0) {
                args.putInt(ARG_ACCOUNT_ID, accountId)
            }
            args.putBoolean(ARG_SHOW_ACCOUNTS, showAccounts)
            fragment.arguments = args
            return fragment
        }
    }
}
