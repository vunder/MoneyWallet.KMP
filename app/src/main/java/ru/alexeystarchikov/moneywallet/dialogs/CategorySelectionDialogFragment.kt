package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.databinding.DialogCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class CategorySelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var categorySelectionDialogListener: CategorySelectionDialogListener? = null
    private lateinit var adapter: CategoryAdapter
    private lateinit var frequentAdapter: FrequentCategoryAdapter
    private var showAccounts: Boolean = false
    private var categoryId = emptyGuid()
    private var accountId = emptyGuid()

    interface CategorySelectionDialogListener {
        fun onCategorySelected(category: Category?)
        fun onAccountSelected(account: Account?)
    }

    fun setOnCategorySelectionDialogListener(listener: CategorySelectionDialogListener?) {
        categorySelectionDialogListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogCategorySelectionBinding.inflate(layoutInflater)
        setupDialog(binding, savedInstanceState ?: requireArguments())
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .create()
    }

    private fun setupDialog(binding: DialogCategorySelectionBinding, bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        adapter = CategoryAdapter(::setSelectedCategory, ::setSelectedAccount)
        frequentAdapter = FrequentCategoryAdapter(::setSelectedCategory)
        binding.recyclerView.adapter = ConcatAdapter(frequentAdapter, adapter)

        showAccounts = bundle.getBoolean(ARG_SHOW_ACCOUNTS, false)
        val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
        if (bundle.containsKey(ARG_CATEGORY_ID)) {
            categoryId = bundle.getUUID(ARG_CATEGORY_ID)
        } else if (!bundle.containsKey(ARG_ACCOUNT_ID) && preferences.contains(PreferencesHelper.LAST_USED_CATEGORY_ID)) {
            categoryId = preferences.getUUID(PreferencesHelper.LAST_USED_CATEGORY_ID)
        }
        if (bundle.containsKey(ARG_ACCOUNT_ID)) {
            accountId = bundle.getUUID(ARG_ACCOUNT_ID)
        } else if (preferences.contains("last_used_transfer_account_id")) {
            accountId = preferences.getUUID("last_used_transfer_account_id")
        }

        lifecycleScope.launch {
            queryCategories("", binding)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.collectLatestChange {
                    queryCategories(it, binding)
                }
            }
        }
        if (preferences.getBoolean("activate_category_search", false)) {
            binding.searchView.isIconified = false
        }

        binding.toolbar.inflateMenu(R.menu.menu_category_selection)
        val addMenuItem = binding.toolbar.menu.findItem(R.id.category_add)
        addMenuItem.setOnMenuItemClickListener {
            lifecycleScope.launch {
                CategoryDialogFragment.edit(parentFragmentManager, emptyGuid())
                    .filterNotNull()
                    .collect { setSelectedCategory(it) }
            }
            true
        }
    }

    private suspend fun queryCategories(
        searchText: String,
        binding: DialogCategorySelectionBinding
    ) {
        val topFrequentCategories = if (searchText.isBlank())
            database.categoryDao.topFrequentCategories
        else
            emptyList()
        frequentAdapter.submitList(topFrequentCategories)

        combine(
            database.categoryDao.getStructured(),
            if (showAccounts)
                database
                    .accountRepo
                    .allWithBalance
                    .filter { it.all { item -> item.balance != null } }
                    .map { it.toMutableList() }
            else
                flowOf(mutableListOf()),
            database.currencyRepo.observeAll
                .map { list -> list.associateBy { it.id } }
        ) { categories, accounts, currencies ->
            if (accounts.isNotEmpty())
                PreferencesHelper.reorderAccountList(accounts, requireContext())
            filterCategories(categories, searchText)
                .map { CategoryItem.CategoryData(it) } +
                    accounts
                        .filter {
                            searchText.isBlank() || it.name.contains(
                                searchText,
                                true
                            )
                        }
                        .map { CategoryItem.AccountData(it, currencies[it.currencyId] ?: Currency.UNKNOWN) }
        }
            .take(1)
            .collect { items ->
                adapter.submitList(items)
                if (categoryId.isNotEmpty()) {
                    //If category in top frequent list then no scroll
                    if (!topFrequentCategories.any { it.id == categoryId }) {
                        val index =
                            items.indexOfFirst { it is CategoryItem.CategoryData && it.category.id == categoryId }
                        (binding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                            topFrequentCategories.size + index,
                            20
                        )
                    }
                    categoryId = emptyGuid()
                } else if (items.any { it is CategoryItem.AccountData }) {
                    if (accountId.isNotEmpty()) {
                        val index =
                            items.indexOfFirst { it is CategoryItem.AccountData && it.account.id == accountId }
                        if (index >= 0)
                            (binding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                                topFrequentCategories.size + index,
                                20
                            )
                        accountId = emptyGuid()
                    }
                }
            }
    }

    private fun updateAccountBalance(account: Account) {
        val balance = database.accountDao.getBalance(account.id)
        if (account.balance == null || account.balance!!.subtract(balance).abs()
                .toDouble() > 1e-6
        ) {
            Log.d(
                "accounts list",
                "viewmodel: [${account.name}] Updating balance from ${account.balance} to $balance"
            )
            account.balance = balance
            database.accountDao.update(account)
            account.balance = null
        }
    }

    private fun setSelectedCategory(category: Category?) {
        if (category != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
            preferences.edit()
                .putUUID(PreferencesHelper.LAST_USED_CATEGORY_ID, category.id)
                .remove("last_used_transfer_account_id")
                .apply()
        }
        if (categorySelectionDialogListener != null) {
            categorySelectionDialogListener!!.onCategorySelected(category)
            dismiss()
        }
    }

    private fun setSelectedAccount(account: Account?) {
        if (account != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
            preferences.edit()
                .remove(PreferencesHelper.LAST_USED_CATEGORY_ID)
                .putUUID("last_used_transfer_account_id", account.id)
                .apply()
        }
        if (categorySelectionDialogListener != null) {
            categorySelectionDialogListener!!.onAccountSelected(account)
            dismiss()
        }
    }

    private fun filterCategories(
        categories: List<CategoryWithLevel>,
        query: String
    ): List<CategoryWithLevel> {
        if (query.isBlank())
            return categories

        val directMatches = categories.filter { it.name.contains(query, true) }
        val result = mutableListOf<CategoryWithLevel>()
        for (match in directMatches) {
            result.add(match)
            var parentId = match.parentId
            while (parentId != null) {
                val p = categories.find { it.id == parentId }
                p?.let { result.add(it) }
                parentId = p?.parentId
            }
        }
        return result.distinctBy { it.id }.sortedBy { "${if (it.isIncome) 0 else 1}${it.fullName}" }
    }

    private class CategoryHolder(
        inflater: LayoutInflater,
        parent: ViewGroup,
        categorySelect: (Category) -> Unit
    ) : RecyclerView.ViewHolder(
        inflater.inflate(R.layout.list_item_simple_category, parent, false)
    ) {
        private val mNameTextView: TextView = itemView.findViewById(R.id.category_name)
        private val mTypeTextView: TextView = itemView.findViewById(R.id.category_type)
        private var mCategory: CategoryWithLevel? = null

        fun bind(category: CategoryWithLevel) {
            mCategory = category
            mNameTextView.text = String.format(
                "%s%s",
                String(CharArray(category.level * 5)).replace('\u0000', ' '),
                mCategory!!.name
            )
            if (mCategory!!.isIncome) {
                mTypeTextView.setText(R.string.category_type_income_short)
                mTypeTextView.setTextColor(
                    ContextCompat.getColor(itemView.context, android.R.color.holo_green_dark)
                )
            } else {
                mTypeTextView.setText(R.string.category_type_expense_short)
                mTypeTextView.setTextColor(
                    ContextCompat.getColor(itemView.context, android.R.color.holo_red_light)
                )
            }
        }

        init {
            itemView.setOnClickListener {
                categorySelect.invoke(mCategory!!.let {
                    Category(
                        id = it.id,
                        name = it.name,
                        isIncome = it.isIncome,
                        description = it.description,
                        fullName = it.fullName,
                        parentId = it.parentId
                    )
                })
            }
        }
    }

    private class AccountHolder(
        inflater: LayoutInflater,
        parent: ViewGroup,
        onAccountSelect: (Account) -> Unit
    ) : RecyclerView.ViewHolder(
        inflater.inflate(
            R.layout.list_item_simple_account,
            parent,
            false
        )
    ) {
        private val mNameTextView: TextView
        private val mBalanceTextView: TextView
        private var mAccount: Account? = null

        fun bind(account: Account?, currency: Currency?) {
            mAccount = account
            mNameTextView.text =
                String.format(
                    itemView.context.getString(R.string.category_transfer),
                    mAccount!!.name
                )
//            if (mAccount!!.balance == null) {
//                mAccount!!.balance = database.accountDao.getBalance(mAccount!!.id)
//                database.accountDao.update(mAccount!!)
//            }
            mBalanceTextView.text = currency!!.amountToText(mAccount!!.balance)
            if ((mAccount!!.balance ?: BigDecimal.ZERO) < BigDecimal.ZERO) {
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

        init {
            itemView.setOnClickListener { onAccountSelect.invoke(mAccount!!) }
            mNameTextView = itemView.findViewById(R.id.account_simple_name)
            mBalanceTextView = itemView.findViewById(R.id.account_simple_balance)
        }
    }

    internal sealed class CategoryItem {
        class CategoryData(val category: CategoryWithLevel) : CategoryItem()
        class AccountData(val account: Account, val currency: Currency) : CategoryItem()
    }

    private class CategoryAdapter(
        private val onCategorySelect: (Category) -> Unit,
        private val onAccountSelect: (Account) -> Unit,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val categories = mutableListOf<CategoryItem>()

        companion object {
            val callback = object : DiffUtil.ItemCallback<CategoryItem>() {
                override fun areItemsTheSame(oldItem: CategoryItem, newItem: CategoryItem) =
                    oldItem is CategoryItem.CategoryData && newItem is CategoryItem.CategoryData && oldItem.category.id == newItem.category.id
                            || oldItem is CategoryItem.AccountData && newItem is CategoryItem.AccountData && oldItem.account.id == newItem.account.id

                override fun areContentsTheSame(oldItem: CategoryItem, newItem: CategoryItem) =
                    oldItem is CategoryItem.CategoryData && newItem is CategoryItem.CategoryData && oldItem.category == newItem.category
                            || oldItem is CategoryItem.AccountData && newItem is CategoryItem.AccountData && oldItem.account == newItem.account
            }
        }

        override fun getItemCount(): Int = categories.size

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = categories[position]
            if (item is CategoryItem.CategoryData) {
                (holder as CategoryHolder).bind(item.category)
            } else if (item is CategoryItem.AccountData) {
                (holder as AccountHolder).bind(item.account, item.currency)
            }
        }

        override fun getItemViewType(position: Int): Int {
            return if (categories[position] is CategoryItem.CategoryData) 0 else 1
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return if (viewType == 1)
                AccountHolder(layoutInflater, parent, onAccountSelect)
            else
                CategoryHolder(layoutInflater, parent, onCategorySelect)
        }

        fun submitList(list: List<CategoryItem>) {
            categories.clear()
            categories.addAll(list)
            notifyDataSetChanged()
        }
    }

    private class TopCategoryHolder(
        inflater: LayoutInflater,
        parent: ViewGroup,
        onClick: (Category) -> Unit
    ) : RecyclerView.ViewHolder(
        inflater.inflate(R.layout.list_item_simple_category, parent, false)
    ) {
        private val mNameTextView: TextView
        private val mTypeTextView: TextView
        private var mCategory: Category? = null
        private val nameBold: Float
        private val typeBold: Float

        fun bind(category: Category?) {
            mCategory = category
            mNameTextView.text = mCategory!!.name
            if (mCategory!!.isIncome) {
                mTypeTextView.setText(R.string.category_type_income_short)
                mTypeTextView.setTextColor(
                    ContextCompat.getColor(
                        itemView.context,
                        android.R.color.holo_green_dark
                    )
                )
            } else {
                mTypeTextView.setText(R.string.category_type_expense_short)
                mTypeTextView.setTextColor(
                    ContextCompat.getColor(
                        itemView.context,
                        android.R.color.holo_red_light
                    )
                )
            }
            mNameTextView.textSize = nameBold
            mNameTextView.setTypeface(null, Typeface.BOLD)
            mTypeTextView.textSize = typeBold
            mTypeTextView.setTypeface(null, Typeface.BOLD)
        }

        init {
            itemView.setOnClickListener { onClick.invoke(mCategory!!) }
            mNameTextView = itemView.findViewById(R.id.category_name)
            mTypeTextView = itemView.findViewById(R.id.category_type)
            nameBold = mNameTextView.textSize / itemView.resources.displayMetrics.density * 1.2f
            typeBold = mTypeTextView.textSize / itemView.resources.displayMetrics.density * 1.2f
        }
    }

    private class FrequentCategoryAdapter(
        private val onClick: (Category) -> Unit
    ) : RecyclerView.Adapter<TopCategoryHolder>() {
        private val categories = mutableListOf<Category>()

        companion object {
            val callback = object : DiffUtil.ItemCallback<Category>() {
                override fun areItemsTheSame(oldItem: Category, newItem: Category) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Category, newItem: Category) =
                    oldItem == newItem
            }
        }

        override fun getItemCount(): Int = categories.size

        override fun onBindViewHolder(holder: TopCategoryHolder, position: Int) {
            val category = categories[position]
            holder.bind(category)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TopCategoryHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return TopCategoryHolder(layoutInflater, parent, onClick)
        }

        fun submitList(list: List<Category>) {
            categories.clear()
            categories.addAll(list)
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
            categoryId: UUID?,
            accountId: UUID? = null,
            showAccounts: Boolean = false
        ): CategorySelectionDialogFragment {
            val fragment = CategorySelectionDialogFragment()
            val args = Bundle()
            if (categoryId != null && categoryId.isNotEmpty()) {
                args.putUUID(ARG_CATEGORY_ID, categoryId)
            } else if (accountId != null && accountId.isNotEmpty()) {
                args.putUUID(ARG_ACCOUNT_ID, accountId)
            }
            args.putBoolean(ARG_SHOW_ACCOUNTS, showAccounts)
            fragment.arguments = args
            return fragment
        }
    }
}
