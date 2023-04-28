package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogBudgetCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableCategoryBinding
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetCategorySelectionDialogFragment : DialogFragment() {
    private var mCategories = emptyList<Category>()
    private var mSelected = mutableSetOf<UUID>()
    private var _binding: DialogBudgetCategorySelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = CategoryAdapter(::select, ::deselect, ::isSelected)

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogBudgetCategorySelectionBinding.inflate(layoutInflater)
        setupDialog(binding, savedInstanceState ?: arguments ?: Bundle())
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.budget_categories)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int -> cancelListener?.invoke() }
            .create()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupDialog(binding: DialogBudgetCategorySelectionBinding, bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = mAdapter

        val ids = ArrayList<UUID>()
        if (bundle.containsKey(ARG_CATEGORIES)) {
            ids.addAll(
                bundle.getStringArray(ARG_CATEGORIES)?.map { it.toUUID() }
                    ?: emptyList())
        }

        lifecycleScope.launch {
            mDatabase.categoryRepo
                .all
                .collect { categories ->
                    mCategories = categories
                    if (ids.isEmpty()) {
                        mSelected.addAll(mCategories.map { it.id })
                    } else {
                        mSelected.addAll(ids)
                    }
                    mAdapter.setItems(mCategories)
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge { mDatabase.categoryDao.getAllFlow(it) }
                    .collectLatest(mAdapter::setItems)
            }
        }

        binding.checkAll.setOnClickListener {
            mSelected.addAll(mAdapter.currentList.map { it.category.id })
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
        }
        binding.uncheckAll.setOnClickListener {
            mSelected.removeAll(mAdapter.currentList.map { it.category.id }.toSet())
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
        }
    }

    private fun getSelectedCategories(): List<Category> =
        mCategories.filter { mSelected.contains(it.id) }

    private fun select(id: UUID, position: Int) {
        mSelected.add(id)

        val localIds = getAllChildren(id)
        if (localIds.isNotEmpty()) {
            mSelected.addAll(localIds)
            mAdapter.notifyItemRangeChanged(position, localIds.size)
        }
    }

    private fun deselect(id: UUID, position: Int) {
        mSelected.remove(id)

        val localIds = getAllChildren(id)
        if (localIds.isNotEmpty()) {
            mSelected.removeAll(localIds)
            mAdapter.notifyItemRangeChanged(position, localIds.size)
        }
    }

    private fun getAllChildren(id: UUID): Set<UUID> {
        val localIds = mutableSetOf(id)
        val queue: MutableList<Category> = ArrayList()
        for (item in mCategories) {
            if (item.id == id) {
                queue.add(item)
                break
            }
        }
        while (queue.isNotEmpty()) {
            val (id1) = queue[0]
            queue.removeAt(0)
            for (i in mCategories.indices) {
                if (mCategories[i].parentId == id1) {
                    queue.add(mCategories[i])
                    localIds.add(mCategories[i].id)
                }
            }
        }
        return localIds
    }

    private fun isSelected(id: UUID): Boolean =
        mSelected.contains(id)

    private class CategoryHolder(
        private val mSelect: (UUID, Int) -> Unit,
        private val mDeselect: (UUID, Int) -> Unit,
        inflater: LayoutInflater,
        parent: ViewGroup
    ) : RecyclerView.ViewHolder(
        ListItemSelectableCategoryBinding.inflate(
            inflater,
            parent,
            false
        ).root
    ), CompoundButton.OnCheckedChangeListener {
        lateinit var mCategory: Category
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.selector)

        fun bind(item: Category, level: Int, isActivated: Boolean) {
            mCheckBox.setOnCheckedChangeListener(null)
            mCategory = item
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                mCategory.name
            )
            mCheckBox.isChecked = isActivated
            mCheckBox.setOnCheckedChangeListener(this)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            if (isChecked) mSelect(mCategory.id, bindingAdapterPosition) else mDeselect(mCategory.id, bindingAdapterPosition)
        }
    }

    private class CategoryAdapter(
        private val mSelect: (UUID, Int) -> Unit,
        private val mDeselect: (UUID, Int) -> Unit,
        private val mIsSelected: (UUID) -> Boolean
    ) : ListAdapter<CategoryAdapter.CategoryItem, CategoryHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<CategoryItem>() {
                override fun areItemsTheSame(oldItem: CategoryItem, newItem: CategoryItem) =
                    oldItem.category.id == newItem.category.id

                override fun areContentsTheSame(oldItem: CategoryItem, newItem: CategoryItem) =
                    oldItem.category.isIncome == newItem.category.isIncome
                            && oldItem.category.description == newItem.category.description
                            && oldItem.category.fullName == newItem.category.fullName
                            && oldItem.category.parentId == newItem.category.parentId
            }
        }

        class CategoryItem(var category: Category, var level: Int)

        override fun getItemId(position: Int): Long =
            getItem(position).category.run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = getItem(position)
            holder.bind(
                category.category,
                category.level,
                mIsSelected(category.category.id)
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return CategoryHolder(mSelect, mDeselect, layoutInflater, parent)
        }

        fun setItems(categories: List<Category>) {
            val newItems: MutableList<CategoryItem> = ArrayList()

            val sorted =
                categories.sortedWith(compareBy<Category> { if (it.isIncome) 0 else 1 }.thenBy {
                    if (!it.fullName.isNullOrBlank()) it.fullName else CategoryHelper.getFullName(
                        it,
                        categories
                    )
                })
            for (i in sorted.indices) {
                if (sorted[i].parentId == null) {
                    fillCategories(sorted[i], 0, sorted, newItems)
                }
            }

            submitList(newItems)
        }

        private fun fillCategories(
            item: Category,
            level: Int,
            categories: List<Category>,
            results: MutableList<CategoryItem>
        ) {
            if (level > 128) {
                return
            }
            results.add(CategoryItem(item, level))
            for (subItem in categories) {
                if (subItem.parentId != null && subItem.parentId == item.id) {
                    fillCategories(subItem, level + 1, categories, results)
                }
            }
        }
    }

    companion object {
        private val ARG_CATEGORIES =
            BudgetCategorySelectionDialogFragment::class.java.name + ".CATEGORIES"

        fun select(
            fragmentManager: FragmentManager,
            categories: List<Category>
        ) = channelFlow {
            val dialog = BudgetCategorySelectionDialogFragment()
            dialog.arguments = Bundle().apply {
                putStringArray(
                    ARG_CATEGORIES,
                    categories.map { it.id.asString() }.toTypedArray()
                )
            }
            dialog.okListener = {
                dialog.lifecycleScope.launch {
                    this@channelFlow.send(dialog.getSelectedCategories())
                    this@channelFlow.channel.close()
                }
            }
            dialog.cancelListener =
                { this@channelFlow.channel.close() }
            dialog.show(fragmentManager, "BudgetCategoriesEditDialog${Date().time}")
            awaitClose()
        }
    }
}
