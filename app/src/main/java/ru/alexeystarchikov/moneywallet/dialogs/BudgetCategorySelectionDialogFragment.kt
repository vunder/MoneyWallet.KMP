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
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.databinding.DialogBudgetCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableCategoryBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetCategorySelectionDialogFragment : DialogFragment() {
    private var mCategories = emptyList<CategoryWithLevel>()
    private var mSelected = mutableSetOf<UUID>()
    private var _binding: DialogBudgetCategorySelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = CategoryAdapter(::select, ::deselect, ::isSelected)

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var okListener: (() -> Unit)? = null
    private var dismissListener: (() -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogBudgetCategorySelectionBinding.inflate(layoutInflater)
        setupDialog(binding, savedInstanceState ?: arguments ?: Bundle())
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.budget_categories)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
            .setNegativeButton(R.string.dialog_cancel, null)
            .create()
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        dismissListener?.invoke()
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
            mDatabase.categoryDao
                .getStructured("")
                .take(1)
                .collect { categories ->
                    mCategories = categories
                    if (ids.isEmpty()) {
                        mSelected.addAll(mCategories.map { it.id })
                    } else {
                        mSelected.addAll(ids)
                    }
                    mAdapter.submitList(mCategories)
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge { query ->
                        mDatabase.categoryDao.getStructured("")
                            .map { it.toMutableList().apply { filterCategories(this, query) } }
                    }
                    .collectLatest(mAdapter::submitList)
            }
        }

        binding.checkAll.setOnClickListener {
            mSelected.addAll(mAdapter.currentList.map { it.id })
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
        }
        binding.uncheckAll.setOnClickListener {
            mSelected.removeAll(mAdapter.currentList.map { it.id }.toSet())
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
        }
    }

    private fun getSelectedCategories(): List<Category> =
        mCategories.filter { mSelected.contains(it.id) }.map {
            Category(
                id = it.id,
                name = it.name,
                isIncome = it.isIncome,
                description = it.description,
                fullName = it.fullName,
                parentId = it.parentId
            )
        }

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
        val queue = mutableListOf<CategoryWithLevel>()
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

    private fun filterCategories(categories: MutableList<CategoryWithLevel>, query: String) {
        if (query.isBlank())
            return

        // Going from the bottom to the top because items will be sorted in a tree:
        // children will always follow right after the parent
        var i = categories.size
        var parentId: UUID? = null
        while (--i >= 0) {
            if (categories[i].name.contains(query, true)) {// Found matching item
                parentId = categories[i].parentId
                while (--i >= 0 && categories[i].level != 0) {// Going up until parent
                    if (categories[i].id == parentId) {
                        parentId = categories[i].parentId
                    } else {
                        categories.removeAt(i)
                    }
                }
            } else {
                categories.removeAt(i)
            }
        }
    }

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
        lateinit var mCategory: CategoryWithLevel
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.selector)

        fun bind(item: CategoryWithLevel, isActivated: Boolean) {
            mCheckBox.setOnCheckedChangeListener(null)
            mCategory = item
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(mCategory.level * 5)).replace('\u0000', ' '),
                mCategory.name
            )
            mCheckBox.isChecked = isActivated
            mCheckBox.setOnCheckedChangeListener(this)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            if (isChecked) mSelect(
                mCategory.id,
                bindingAdapterPosition
            ) else mDeselect(mCategory.id, bindingAdapterPosition)
        }
    }

    private class CategoryAdapter(
        private val mSelect: (UUID, Int) -> Unit,
        private val mDeselect: (UUID, Int) -> Unit,
        private val mIsSelected: (UUID) -> Boolean
    ) : ListAdapter<CategoryWithLevel, CategoryHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<CategoryWithLevel>() {
                override fun areItemsTheSame(
                    oldItem: CategoryWithLevel,
                    newItem: CategoryWithLevel
                ) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(
                    oldItem: CategoryWithLevel,
                    newItem: CategoryWithLevel
                ) =
                    oldItem.isIncome == newItem.isIncome
                            && oldItem.description == newItem.description
                            && oldItem.fullName == newItem.fullName
                            && oldItem.parentId == newItem.parentId
            }
        }

        override fun getItemId(position: Int): Long =
            getItem(position).run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = getItem(position)
            holder.bind(
                category,
                mIsSelected(category.id)
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return CategoryHolder(mSelect, mDeselect, layoutInflater, parent)
        }
    }

    companion object {
        private val ARG_CATEGORIES =
            BudgetCategorySelectionDialogFragment::class.java.name + ".CATEGORIES"

        fun select(
            fragmentManager: FragmentManager,
            categories: List<Category>
        ) = callbackFlow {
            BudgetCategorySelectionDialogFragment().apply {
                arguments = Bundle().apply {
                    putStringArray(
                        ARG_CATEGORIES,
                        categories.map { it.id.asString() }.toTypedArray()
                    )
                }
                okListener = { trySend(getSelectedCategories()) }
                dismissListener = { close() }
                show(fragmentManager, "BudgetCategoriesEditDialog${Date().time}")
                awaitClose()
            }
        }
    }
}
