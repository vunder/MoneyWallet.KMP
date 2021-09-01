package ru.alexeystarchikov.moneywallet.Reports.dialogs

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.SelectionTracker.SelectionPredicate
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.core.Maybe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReportCategorySelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper.getFullName
import ru.alexeystarchikov.moneywallet.models.Category
import java.util.*
import javax.inject.Inject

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
    private var tracker: SelectionTracker<Long>? = null
    private var items: List<Category>? = null
    private var ignoreRecursiveSelection = false
    private var _binding: DialogReportCategorySelectionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel =
            ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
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

    private fun checkUncheckAll(button: Button) {
        if (tracker != null) {
            if (button.id == R.id.uncheckAll) {
                tracker!!.clearSelection()
            } else if (button.id == R.id.checkAll) {
                val ids: MutableList<Long> = ArrayList(items!!.size)
                ignoreRecursiveSelection = maxCount > 0
                for ((id) in items!!) {
                    ids.add(id.toLong())
                }
                tracker!!.setItemsSelected(ids, true)
                ignoreRecursiveSelection = false
            }
        }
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
        binding.checkAll.setOnClickListener { checkUncheckAll(it as Button) }
        binding.uncheckAll.setOnClickListener { checkUncheckAll(it as Button) }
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
                    MyStableIdKeyProvider(binding.recyclerView),
                    object : ItemDetailsLookup<Long>() {
                        override fun getItemDetails(e: MotionEvent): ItemDetails<Long>? {
                            val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                            if (view != null) {
                                val vh = binding.recyclerView.getChildViewHolder(view)
                                if (vh != null) {
                                    return object : ItemDetails<Long>() {
                                        override fun getPosition(): Int {
                                            return vh.bindingAdapterPosition
                                        }

                                        override fun getSelectionKey(): Long {
                                            return vh.itemId
                                        }
                                    }
                                }
                            }
                            return null
                        }
                    },
                    StorageStrategy.createLongStorage()
                )
                    .withSelectionPredicate(object : SelectionPredicate<Long>() {
                        override fun canSetStateForKey(key: Long, nextState: Boolean): Boolean {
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
                        ids = IntArray(topCategories.size)
                        for (i in topCategories.indices) {
                            ids[i] = topCategories[i].id
                        }
                    }
                }
                if (ids != null) {
                    for (id in ids) {
                        tracker!!.select(id.toLong())
                    }
                } else {
                    for (i in 0 until if (maxCount > 0) maxCount else list.size) {
                        tracker!!.select(list[i].id.toLong())
                    }
                }
                tracker!!.addObserver(object : SelectionTracker.SelectionObserver<Long>() {
                    override fun onItemStateChanged(key: Long, selected: Boolean) {
                        if (ignoreRecursiveSelection) return
                        ignoreRecursiveSelection = true
                        val localIds: MutableList<Long> = ArrayList()
                        val queue: MutableList<Category> = ArrayList()
                        val id = key.toInt()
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
                                    localIds.add(items!![i].id.toLong())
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
                val idsArray = IntArray(tracker!!.selection.size())
                var i = 0
                for (id in tracker!!.selection) {
                    idsArray[i++] = id.toInt()
                }
                if (idsArray.isEmpty() && !canIncludeEmptyCategory) {
                    viewModel!!.configuration.categories = null
                } else {
                    viewModel!!.configuration.categories = idsArray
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
        private var category: Category? = null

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
            val key = category!!.id.toLong()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class CategoryAdapter : RecyclerView.Adapter<CategoryHolder>() {
        private var mCategories = emptyList<CategoryItem>()
        private var tracker: SelectionTracker<Long>? = null

        fun setTracker(tracker: SelectionTracker<Long>?) {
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
                    tracker!!.isSelected(category.category.id.toLong())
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

        override fun getItemId(position: Int): Long {
            if (position < 0 || position >= this.itemCount) return -1
            return mCategories[position].category.id.toLong()
        }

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
            fm: FragmentManager,
            settings: ReportSettings,
            maxCount: Int? = null
        ): Maybe<Unit> {
            return Maybe.create { s ->
                val dialog = CategoriesSelectionDialogFragment()
                val args = Bundle()
                args.putInt(ARG_TYPE, settings.getInt())
                if (maxCount != null && maxCount > 0) {
                    args.putInt(ARG_MAX_COUNT, maxCount)
                }
                dialog.arguments = args
                dialog.okListener = {
                    dialog.saveState()
                    s.onSuccess(Unit)
                }
                dialog.cancelListener = { s.onComplete() }
                dialog.show(fm, "ReportCategoriesEditDialog" + Date().time)
            }
        }
    }
}
