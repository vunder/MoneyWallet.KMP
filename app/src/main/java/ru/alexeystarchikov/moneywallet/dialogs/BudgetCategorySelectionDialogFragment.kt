package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogBudgetCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableCategoryBinding
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Category
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetCategorySelectionDialogFragment : DialogFragment() {
    private var mAdapter: CategoryAdapter? = null
    private var mCategories = emptyList<Category>()
    private lateinit var mTracker: SelectionTracker<String>
    private var ignoreRecursiveSelection = false
    private var _binding: DialogBudgetCategorySelectionBinding? = null
    private val binding get() = _binding!!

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
        binding.checkAll.setOnClickListener {
            ignoreRecursiveSelection = true
            mTracker.setItemsSelected(mCategories.map { it.id.asString() }, true)
            ignoreRecursiveSelection = false
        }
        binding.uncheckAll.setOnClickListener {
            mTracker.clearSelection()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        mAdapter = CategoryAdapter()
        binding.recyclerView.adapter = mAdapter
        val ids = ArrayList<UUID>()
        if (bundle.containsKey(ARG_CATEGORIES)) {
            ids.addAll(
                bundle.getStringArray(ARG_CATEGORIES)?.map { it.toUUID() }
                    ?: emptyList())
        }
        mTracker = SelectionTracker.Builder(
            "BudgetCategoriesSelector",
            binding.recyclerView,
            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                override fun getKey(position: Int): String {
                    return mCategories[position].id.asString()
                }

                override fun getPosition(key: String): Int {
                    val id = key.toUUID()
                    return mCategories.indexOfFirst { it.id == id }
                }
            },
            object : ItemDetailsLookup<String>() {
                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                    if (view != null) {
                        val vh = binding.recyclerView.getChildViewHolder(view)
                        if (vh is CategoryHolder) {
                            return object : ItemDetails<String>() {
                                override fun getPosition(): Int =
                                    vh.bindingAdapterPosition

                                override fun getSelectionKey(): String =
                                    vh.category.id.asString()
                            }
                        }
                    }
                    return null
                }
            },
            StorageStrategy.createStringStorage()
        )
            .withSelectionPredicate(object : SelectionTracker.SelectionPredicate<String>() {
                override fun canSetStateForKey(key: String, nextState: Boolean): Boolean = true

                override fun canSetStateAtPosition(position: Int, nextState: Boolean): Boolean =
                    true

                override fun canSelectMultiple(): Boolean = true
            })
            .build()
        ids.forEach { mTracker.select(it.asString()) }
        mTracker.addObserver(object : SelectionTracker.SelectionObserver<String>() {
            override fun onItemStateChanged(key: String, selected: Boolean) {
                if (ignoreRecursiveSelection) return
                ignoreRecursiveSelection = true
                val localIds: MutableList<String> = ArrayList()
                val queue: MutableList<Category> = ArrayList()
                val id = key.toUUID()
                for (item in mCategories) {
                    if (item.id == id) {
                        queue.add(item)
                        break
                    }
                }
                var selectedCount = mTracker.selection.size()
                while (queue.isNotEmpty()) {
                    val (id1) = queue[0]
                    queue.removeAt(0)
                    for (i in mCategories.indices) {
                        if (mCategories[i].parentId == id1) {
                            queue.add(mCategories[i])
                            localIds.add(mCategories[i].id.asString())
                            ++selectedCount
                        }
                    }
                }
                if (localIds.isNotEmpty()) mTracker.setItemsSelected(localIds, selected)
                ignoreRecursiveSelection = false
            }

            override fun onSelectionChanged() {
            }
        })
        mAdapter?.setTracker(mTracker)
        lifecycleScope.launch {
            mDatabase.categoryRepo
                .all
                .collect { categories ->
                    mCategories = categories
                    mAdapter?.setItems(mCategories)
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.collectLatestChange(::queryCategories)
            }
        }
    }

    private fun queryCategories(searchText: String) {
//        mDatabase
//            .categoryDao
//            .getAll(searchText)
//            .observe(this) { mAdapter?.submitList(it) }
    }

    private fun getSelectedCategories(): List<Category> =
        mCategories.filter { mTracker.selection.contains(it.id.asString()) }

    private class CategoryHolder(
        private val tracker: SelectionTracker<String>,
        inflater: LayoutInflater,
        parent: ViewGroup
    ) : RecyclerView.ViewHolder(
        ListItemSelectableCategoryBinding.inflate(
            inflater,
            parent,
            false
        ).root
    ), CompoundButton.OnCheckedChangeListener {
        lateinit var category: Category
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.selector)

        fun bind(item: Category, level: Int, isActivated: Boolean) {
            category = item
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                category.name
            )
            mCheckBox.isChecked = isActivated
        }

        fun unbind() {
            mCheckBox.setOnCheckedChangeListener(null)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = category.id.asString()
            if (isChecked) tracker.select(key) else tracker.deselect(key)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private class CategoryAdapter(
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

        private lateinit var tracker: SelectionTracker<String>

        fun setTracker(tracker: SelectionTracker<String>) {
            this.tracker = tracker
        }

        class CategoryItem(var category: Category, var level: Int)

        override fun getItemId(position: Int): Long =
            getItem(position).category.run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = getItem(position)
            holder.bind(
                category.category,
                category.level,
                tracker.isSelected(category.category.id.asString())
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return CategoryHolder(tracker, layoutInflater, parent)
        }

        override fun onViewRecycled(holder: CategoryHolder) {
            holder.unbind()
            super.onViewRecycled(holder)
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
