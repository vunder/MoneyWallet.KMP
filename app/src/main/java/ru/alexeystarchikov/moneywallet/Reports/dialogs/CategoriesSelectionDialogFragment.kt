package ru.alexeystarchikov.moneywallet.Reports.dialogs

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.SelectionTracker.SelectionPredicate
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.databinding.DialogReportCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper.getFullName
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Category
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class CategoriesSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null

    private var viewModel: CustomReportViewModel? = null
    private var includeEmptyCategory = false
    private var canIncludeEmptyCategory = false
    private var reportSettings: ReportSettings? = null
    private var maxCount = 0
    private var tracker: SelectionTracker<String>? = null
    private var items: List<Category>? = null
    private var ignoreRecursiveSelection = false
    private var _binding: DialogReportCategorySelectionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            arguments?.getSerializable("presenter", ReportPresenter::class.java)
        else
            arguments?.getSerializable("presenter") as? ReportPresenter
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
            viewModel?.setPresenter(presenter, requireActivity())
            includeEmptyCategory = viewModel?.configuration?.considerEmptyCategory() ?: false
        }
        reportSettings = ReportSettings.fromInt(arguments?.getInt(ARG_TYPE) ?: 0)
        maxCount = arguments?.getInt(ARG_MAX_COUNT, 0) ?: 0
        canIncludeEmptyCategory = reportSettings == ReportSettings.Categories
    }

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportCategorySelectionBinding.inflate(layoutInflater)
        setupDialog()
        val builder = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.report_settings_categories)
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int -> cancelListener?.invoke() }
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
        val dialog = builder.create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun includeEmptyCategoryChecked(checked: Boolean) {
        includeEmptyCategory = checked
        raiseNoneSelected()
    }

    private fun raiseNoneSelected() {
        val none =
            (!canIncludeEmptyCategory || !includeEmptyCategory) && (tracker == null || !tracker!!.hasSelection())
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = !none
            }
        }
    }

    private fun setupDialog() {
        binding.includeEmptyCategory.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyCategoryChecked(isChecked) }
            visibility = if (canIncludeEmptyCategory) View.VISIBLE else View.GONE
            isChecked = includeEmptyCategory
        }
        binding.checkAll.setOnClickListener {
            ignoreRecursiveSelection = maxCount > 0
            tracker?.setItemsSelected(items!!.map { it.id.asString() }, true)
            ignoreRecursiveSelection = false
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            tracker?.clearSelection()
            raiseNoneSelected()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val adapter = CategoryAdapter()
        binding.recyclerView.adapter = adapter
        if (database.categoryDao.hasItems()) {
            val list = when (reportSettings) {
                ReportSettings.Categories, ReportSettings.SeveralCategories -> database.categoryDao.all()
                ReportSettings.IncomeCategories -> database.categoryDao.allIncome()
                ReportSettings.ExpenseCategories -> database.categoryDao.allExpense()
                else -> emptyList()
            }
            if (list.isNotEmpty()) {
                items = list
                adapter.setItems(list)
                tracker = SelectionTracker.Builder(
                    "mySelection",
                    binding.recyclerView,
                    object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                        override fun getKey(position: Int): String =
                            (binding.recyclerView.adapter as CategoryAdapter).mCategories[position].category.id.asString()

                        override fun getPosition(key: String): Int {
                            val id = key.toUUID()
                            return (binding.recyclerView.adapter as CategoryAdapter).mCategories.indexOfFirst { it.category.id == id }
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
                                            vh.category!!.id.asString()
                                    }
                                }
                            }
                            return null
                        }
                    },
                    StorageStrategy.createStringStorage()
                )
                    .withSelectionPredicate(object : SelectionPredicate<String>() {
                        override fun canSetStateForKey(key: String, nextState: Boolean): Boolean {
                            if (nextState && maxCount > 0 && tracker!!.selection.size() >= maxCount) {
                                Toast.makeText(
                                    context,
                                    "You cannot select more than 5 categories",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            return !nextState || maxCount <= 0 || tracker!!.selection.size() < maxCount
                        }

                        override fun canSetStateAtPosition(
                            position: Int,
                            nextState: Boolean
                        ): Boolean {
                            if (nextState && maxCount > 0 && tracker!!.selection.size() >= maxCount) {
                                Toast.makeText(
                                    context,
                                    "You cannot select more than 5 categories",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            return !nextState || maxCount <= 0 || tracker!!.selection.size() < maxCount
                        }

                        override fun canSelectMultiple(): Boolean {
                            return true
                        }
                    })
                    .build()
                var ids = viewModel!!.configuration.categories
                if (reportSettings == ReportSettings.SeveralCategories && ids == null) {
                    //Getting top 5 most frequently used categories for Dynamics in Categories report
                    val topCategories = database.categoryDao.getTopFrequentCategories(5)
                    if (topCategories.isNotEmpty()) {
                        ids = topCategories.map { it.id }
                    }
                }
                if (ids != null) {
                    ids.forEach { tracker!!.select(it.asString()) }
                } else {
                    for (i in 0 until if (maxCount > 0) maxCount else list.size) {
                        tracker!!.select(list[i].id.asString())
                    }
                }
                tracker!!.addObserver(object : SelectionTracker.SelectionObserver<String>() {
                    override fun onItemStateChanged(key: String, selected: Boolean) {
                        if (ignoreRecursiveSelection) return
                        ignoreRecursiveSelection = true
                        val localIds: MutableList<String> = ArrayList()
                        val queue: MutableList<Category> = ArrayList()
                        val id = key.toUUID()
                        for (item in items!!) {
                            if (item.id == id) {
                                queue.add(item)
                                break
                            }
                        }
                        var selectedCount = tracker!!.selection.size()
                        while (queue.isNotEmpty()) {
                            val (id1) = queue[0]
                            queue.removeAt(0)
                            for (i in items!!.indices) {
                                if (selected && maxCount > 0 && selectedCount >= maxCount) break
                                if (items!![i].parentId == id1) {
                                    queue.add(items!![i])
                                    localIds.add(items!![i].id.asString())
                                    ++selectedCount
                                }
                            }
                            if (selected && maxCount > 0 && selectedCount >= maxCount) break
                        }
                        if (localIds.isNotEmpty()) tracker!!.setItemsSelected(localIds, selected)
                        ignoreRecursiveSelection = false
                    }

                    override fun onSelectionChanged() {
                        raiseNoneSelected()
                    }
                })
                adapter.setTracker(tracker)
            }
        } else {
            val list: List<Category> = ArrayList()
            adapter.setItems(list)
        }
        raiseNoneSelected()
    }

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.size() != items!!.size) {
                //Selected some categories
                if (!tracker!!.hasSelection() && !canIncludeEmptyCategory) {
                    viewModel!!.configuration.categories = null
                } else {
                    viewModel!!.configuration.categories = tracker!!.selection.map { it.toUUID() }
                }
            } else {
                //Selected all categories
                viewModel!!.configuration.categories = null
            }
        }
        if (canIncludeEmptyCategory) {
            viewModel!!.configuration.setConsiderEmptyCategory(includeEmptyCategory)
        }
    }

    private inner class CategoryHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_report_category,
                parent,
                false
            )
        ), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        var category: Category? = null

        fun bind(category: Category?, level: Int, isActivated: Boolean) {
            this.category = category
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                category!!.name
            )
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = category!!.id.asString()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class CategoryAdapter : RecyclerView.Adapter<CategoryHolder>() {
        var mCategories = emptyList<CategoryItem>()
        private var tracker: SelectionTracker<String>? = null

        fun setTracker(tracker: SelectionTracker<String>?) {
            this.tracker = tracker
        }

        override fun getItemCount(): Int {
            return mCategories.size
        }

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = mCategories[position]
            if (tracker != null) {
                holder.bind(
                    category.category,
                    category.level,
                    tracker!!.isSelected(category.category.id.asString())
                )
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(context)
            return CategoryHolder(layoutInflater, parent)
        }

        fun setItems(categories: List<Category>) {
            val newItems: MutableList<CategoryItem> = ArrayList()

            val sorted =
                categories.sortedWith(compareBy<Category> { if (it.isIncome) 0 else 1 }.thenBy {
                    if (!it.fullName.isNullOrBlank()) it.fullName else getFullName(
                        it,
                        categories
                    )
                })
            for (i in sorted.indices) {
                if (sorted[i].parentId == null) {
                    fillCategories(sorted[i], 0, sorted, newItems)
                }
            }

            val diffResult = DiffUtil.calculateDiff(CategoryDiffCallback(mCategories, newItems))
            mCategories = newItems.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        private fun fillCategories(
            item: Category,
            level: Int,
            categories: List<Category>,
            results: MutableList<CategoryItem>
        ) {
            if (level > MAX_PARENT_LEVEL) {
                return
            }
            results.add(CategoryItem(item, level))
            for (subItem in categories) {
                if (subItem.parentId != null && subItem.parentId == item.id) {
                    fillCategories(subItem, level + 1, categories, results)
                }
            }
        }

        override fun getItemId(position: Int): Long =
            mCategories[position].category.run { id.mostSignificantBits xor id.leastSignificantBits }

        inner class CategoryItem(var category: Category, var level: Int)

        inner class CategoryDiffCallback(
            private val oldItems: List<CategoryItem>,
            private var newItems: List<CategoryItem>
        ) : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size

            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldItems[oldItemPosition].category.id == newItems[newItemPosition].category.id

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldItem = oldItems[oldItemPosition].category
                val newItem = newItems[newItemPosition].category
                return oldItem.name == newItem.name
                        && oldItem.description == newItem.description
                        && oldItem.parentId == newItem.parentId
            }
        }

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        private const val ARG_TYPE = "CATEGORIES_TYPE"
        private const val ARG_MAX_COUNT = "CATEGORIES_MAX_COUNT"
        private const val MAX_PARENT_LEVEL = 128

        @JvmStatic
        fun select(
            presenter: ReportPresenter,
            fm: FragmentManager,
            settings: ReportSettings,
            maxCount: Int? = null
        ) = channelFlow {
            val dialog = CategoriesSelectionDialogFragment()
            val args = bundleOf("presenter" to presenter)
            args.putInt(ARG_TYPE, settings.getInt())
            if (maxCount != null && maxCount > 0) {
                args.putInt(ARG_MAX_COUNT, maxCount)
            }
            dialog.arguments = args
            dialog.okListener = {
                dialog.saveState()
                dialog.lifecycleScope.launch {
                    this@channelFlow.send(Unit)
                    this@channelFlow.channel.close()
                }
            }
            dialog.cancelListener = { this@channelFlow.channel.close() }
            dialog.show(fm, "ReportCategoriesEditDialog" + Date().time)
            awaitClose()
        }
    }
}
