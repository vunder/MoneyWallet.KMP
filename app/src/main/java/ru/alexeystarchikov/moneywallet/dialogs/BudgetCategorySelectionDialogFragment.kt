package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogBudgetCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableCategoryBinding
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class BudgetCategorySelectionDialogFragment : DialogFragment() {
    private var mSelectionDialogListener: ((List<Category>) -> Unit)? = null
    private var mAdapter: CategoryAdapter? = null
    private lateinit var mCategories: List<Category>

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    fun setOnBudgetCategorySelectionDialogListener(listener: ((List<Category>) -> Unit)?) {
        mSelectionDialogListener = listener
    }

    private fun raiseSelection(categories: List<Category>) {
        mSelectionDialogListener?.invoke(categories)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogBudgetCategorySelectionBinding.inflate(layoutInflater)
        setupDialog(binding, (savedInstanceState ?: arguments)!!)
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                raiseSelection(mCategories.filter { mAdapter!!.selected.contains(it.id) })
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.cancel() }
            .create()
    }

    private fun setupDialog(binding: DialogBudgetCategorySelectionBinding, bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val ids = ArrayList<UUID>()
        if (bundle.containsKey(ARG_CATEGORIES)) {
            ids.addAll(
                bundle.getStringArray(ARG_CATEGORIES)?.map { it.toUUID() }
                    ?: emptyList())
        }
        mAdapter = CategoryAdapter(ids)
        binding.recyclerView.adapter = mAdapter
        lifecycleScope.launch {
            mDatabase.categoryRepo
                .all
                .collect { categories ->
                    if (ids.isEmpty()) {
                        ids.addAll(categories.map { it.id })
                    }
                    mCategories = categories
                    mAdapter!!.setItems(mCategories)
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.collectLatestChange(::queryCategories)
            }
        }

        binding.checkAll.setOnClickListener {
            mAdapter?.selected?.clear()
            mAdapter?.selected?.addAll(mCategories.map { it.id })
            mAdapter?.notifyItemRangeChanged(0, mCategories.size)
        }
        binding.uncheckAll.setOnClickListener {
            mAdapter?.selected?.clear()
            mAdapter?.setItems(mCategories)
            mAdapter?.notifyItemRangeChanged(0, mCategories.size)
        }
    }

    private fun queryCategories(searchText: String) {
        mDatabase
            .categoryDao
            .getAll(searchText)
            .observe(this) { mAdapter!!.setItems(it) }
    }

    private interface CategoryListener {
        fun onCheckCategory(item: Category)
        fun onUncheckCategory(item: Category)
    }

    private inner class CategoryHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(
            ListItemSelectableCategoryBinding.inflate(
                inflater,
                parent,
                false
            ).root
        ), View.OnClickListener {
        lateinit var category: Category
        private var selected = false
        private val mNameTextView: TextView = itemView.findViewById(R.id.name)
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.selector)
        private var mListener: CategoryListener? = null

        fun bind(item: Category, selected: Boolean, listener: CategoryListener?) {
            category = item
            this.selected = selected
            mListener = listener
            mNameTextView.text = item.fullName
            mNameTextView.setOnClickListener(this)
            mCheckBox.isChecked = selected
            mCheckBox.setOnClickListener(this)
            itemView.setOnClickListener {
                if (this.selected) {
                    mListener?.onCheckCategory(category)
                } else {
                    mListener?.onUncheckCategory(category)
                }
            }
        }

        fun unbind() {
            itemView.setOnClickListener(null)
            mNameTextView.setOnClickListener(null)
            mCheckBox.setOnClickListener(null)
        }

        override fun onClick(view: View) {
            selected = !selected
            mCheckBox.isChecked = selected
            itemView.performClick()
        }
    }

    private inner class CategoryAdapter(private val selectedItems: MutableList<UUID>) :
        RecyclerView.Adapter<CategoryHolder>() {
        private var categories: List<Category> = ArrayList()

        override fun getItemCount(): Int = categories.size

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = categories[position]
            holder.bind(
                category,
                selectedItems.contains(category.id),
                object : CategoryListener {
                    override fun onCheckCategory(item: Category) {
                        val value = item.id
                        if (!selectedItems.contains(value)) selectedItems.add(value)
                    }

                    override fun onUncheckCategory(item: Category) {
                        val value = item.id
                        if (selectedItems.contains(value)) selectedItems.remove(value)
                    }
                }
            )
        }

        override fun onViewRecycled(holder: CategoryHolder) {
            holder.itemView.setOnClickListener(null)
            holder.unbind()
            super.onViewRecycled(holder)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(context)
            return CategoryHolder(layoutInflater, parent)
        }

        fun setItems(items: List<Category>) {
            val diffResult = DiffUtil.calculateDiff(CategoryDiffCallback(categories, items))
            categories = items.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        val selected: MutableList<UUID>
            get() = selectedItems

        inner class CategoryDiffCallback(
            val oldItems: List<Category>,
            var newItems: List<Category>
        ) : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size

            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldItems[oldItemPosition].id == newItems[newItemPosition].id

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldCategory = oldItems[oldItemPosition]
                val newCategory = newItems[newItemPosition]
                return oldCategory.name == newCategory.name
                        && oldCategory.isIncome == newCategory.isIncome
                        && oldCategory.description == newCategory.description
                        && oldCategory.fullName == newCategory.fullName
                        && oldCategory.parentId == newCategory.parentId
            }
        }
    }

    companion object {
        private val ARG_CATEGORIES =
            BudgetCategorySelectionDialogFragment::class.java.name + ".CATEGORIES"

        fun newInstance(categories: List<Category>?): BudgetCategorySelectionDialogFragment {
            val fragment = BudgetCategorySelectionDialogFragment()
            val args = Bundle()
            if (categories != null && categories.isNotEmpty()) {
                args.putStringArray(
                    ARG_CATEGORIES,
                    categories.map { UUIDTypeConverter.fromUUID(it.id) }.toTypedArray()
                )
            }
            fragment.arguments = args
            return fragment
        }
    }
}
