package ru.alexeystarchikov.moneywallet

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.CategoryItemMenuBinding
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsCategoriesBinding
import ru.alexeystarchikov.moneywallet.dialogs.CategoryDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.changeSearchViewTextColor
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import java.util.*
import javax.inject.Inject

class CategoriesCatalogFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var viewModel: CategoriesViewModel
    private var _binding: FragmentCatalogsCategoriesBinding? = null
    private val binding get() = _binding!!
    private var _currentId: UUID? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[CategoriesViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCatalogsCategoriesBinding.inflate(inflater, container, false)

        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = CategoriesAdapter { category ->
            requireActivity().supportFragmentManager.let {
                CategoryMenuBottomSheetFragment.newInstance(category).apply {
                    onEdit = ::edit
                    onDelete = ::delete
                    show(it, tag)
                }
            }
        }
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.addCategory.show()
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && binding.addCategory.isShown) binding.addCategory.hide()
            }
        })
        binding.addCategory.setOnClickListener { addCategory() }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        lifecycleScope.launchWhenStarted {
            viewModel.categoriesTree.collect {
                (binding.recyclerView.adapter as? CategoriesAdapter)?.setItems(it)
                if (_currentId != null) {
                    binding.recyclerView.smoothScrollToPosition(it.indexOfFirst { c -> c.id == _currentId })
                    _currentId = null
                }
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_catalogs_receivers, menu)
        val searchView = menu.findItem(R.id.account_details_menu_search).actionView as SearchView
        requireContext().changeSearchViewTextColor(searchView)

        lifecycleScope.launchWhenStarted {
            searchView.collectLatestChange { viewModel.setQuery(it) }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return false
    }

    private fun addCategory() {
        CategoryDialogFragment.edit(parentFragmentManager, emptyGuid()).subscribe()
    }

    private fun edit(category: Category) {
        CategoryDialogFragment.edit(parentFragmentManager, category.id)
            .doOnSuccess { _currentId = it.id }
            .doOnComplete { _currentId = null }
            .subscribe()
    }

    private fun delete(category: Category) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.category_delete_title)
            .setMessage(getString(R.string.category_delete_message, category.name.trim()))
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.category_delete) { _: DialogInterface?, _: Int ->
                viewModel.delete(category)
            }
            .setCancelable(true)
            .show()
    }

    private inner class CategoryHolder(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        private val onContextMenuHandler: (Category) -> Unit
    ) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_category, parent, false)) {
        private val mNameTextView: TextView = itemView.findViewById(R.id.category_name)
        private val mTypeTextView: TextView = itemView.findViewById(R.id.category_type)
        private lateinit var category: Category

        fun bind(category: Category) {
            this.category = category
            mNameTextView.text = category.name
            mTypeTextView.setText(if (category.isIncome) R.string.category_type_income_short else R.string.category_type_expense_short)
            mTypeTextView.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    (if (category.isIncome) R.color.amountPositive else R.color.amountNegative)
                )
            )
        }

        init {
            itemView.setOnCreateContextMenuListener { _, _, _ -> onContextMenuHandler(category) }
        }
    }

    private inner class CategoriesAdapter(
        private val onContextMenuHandler: (Category) -> Unit
    ) : RecyclerView.Adapter<CategoryHolder>() {
        private var mCategories: List<Category> = emptyList()

        override fun getItemCount(): Int = mCategories.size

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = mCategories[position]
            holder.bind(category)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return CategoryHolder(layoutInflater, parent, onContextMenuHandler)
        }

        fun setItems(categories: List<Category>) {
            val diffResult = DiffUtil.calculateDiff(CategoryDiffCallback(mCategories, categories))
            mCategories = categories.toList()
            diffResult.dispatchUpdatesTo(this)
        }
    }

    private class CategoryDiffCallback(
        private val oldItems: List<Category>,
        private var newItems: List<Category>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int =
            oldItems.size

        override fun getNewListSize(): Int =
            newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition].id == newItems[newItemPosition].id

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldItems[oldItemPosition]
            val newItem = newItems[newItemPosition]
            return oldItem.name == newItem.name
                    && oldItem.isIncome == newItem.isIncome
                    && oldItem.description == newItem.description
                    && oldItem.fullName == newItem.fullName
        }
    }

    class CategoryMenuBottomSheetFragment(
        private val category: Category
    ) : BottomSheetDialogFragment() {
        var onEdit: ((Category) -> Unit)? = null
        var onDelete: ((Category) -> Unit)? = null

        override fun getTheme(): Int = R.style.BottomSheetDialogTheme

        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
            BottomSheetDialog(requireContext(), theme)

        @SuppressLint("SetTextI18n")
        override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View {
            val binding = CategoryItemMenuBinding.inflate(inflater, container, false)

            binding.name.text = category.name
            binding.edit.setOnClickListener { invoke(onEdit) }
            binding.delete.setOnClickListener { invoke(onDelete) }

            return binding.root
        }

        private fun invoke(function: ((Category) -> Unit)?) {
            lifecycleScope.launch {
                delay(200)
                function?.invoke(category)
                dismissAllowingStateLoss()
            }
        }

        companion object {
            fun newInstance(category: Category) = CategoryMenuBottomSheetFragment(category)
        }
    }

    companion object {
        fun newInstance(): CategoriesCatalogFragment =
            CategoriesCatalogFragment()
    }
}
