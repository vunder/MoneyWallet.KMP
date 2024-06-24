package ru.alexeystarchikov.moneywallet

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoriesCatalogContent
import ru.alexeystarchikov.moneywallet.databinding.CategoryItemMenuBinding
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsCategoriesBinding
import ru.alexeystarchikov.moneywallet.dialogs.CategoryDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import java.util.*

@AndroidEntryPoint
class CategoriesCatalogFragment : ComposableFragmentBase() {
    private val viewModel: CategoriesViewModel by activityViewModels()
    private var _binding: FragmentCatalogsCategoriesBinding? = null
    private val binding get() = _binding!!
    private var _currentId: UUID? = null

//    override fun onCreateView(
//        inflater: LayoutInflater, container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        _binding = FragmentCatalogsCategoriesBinding.inflate(inflater, container, false)
//
//        binding.recyclerView.layoutManager = LinearLayoutManager(context)
//        binding.recyclerView.adapter = CategoriesAdapter { category ->
//            requireActivity().supportFragmentManager.let {
//                CategoryMenuBottomSheetFragment.newInstance(category).apply {
//                    onEdit = ::edit
//                    onDelete = ::delete
//                    show(it, tag)
//                }
//            }
//        }
//        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
//            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
//                if (newState == RecyclerView.SCROLL_STATE_IDLE) _binding?.addCategory?.show()
//                super.onScrollStateChanged(recyclerView, newState)
//            }
//
//            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
//                if (dy > 0 || dy < 0 && binding.addCategory.isShown) _binding?.addCategory?.hide()
//            }
//        })
//        binding.addCategory.setOnClickListener { addCategory() }
//
//        return binding.root
//    }

    @Composable
    override fun ComposableContent() {
        val categories by viewModel.categories.collectAsState()
        CategoriesCatalogContent(
            modifier = Modifier,//.padding(16.dp),
            categories = categories
        )
    }

//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        super.onViewCreated(view, savedInstanceState)
//
//        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.RESUMED) {
//                viewModel.categoriesTree.collect {
//                    (binding.recyclerView.adapter as? CategoriesAdapter)?.submitList(it)
//                    if (_currentId != null) {
//                        val positionIndex = it.indexOfFirst { c -> c.id == _currentId }
//                        if (positionIndex >= 0)
//                            binding.recyclerView.smoothScrollToPosition(positionIndex)
//                        _currentId = null
//                    }
//                }
//            }
//        }
//    }

//    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
//        menuInflater.inflate(R.menu.menu_catalogs_receivers, menu)
//        val searchView = menu.findItem(R.id.account_details_menu_search).actionView as SearchView
//
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                searchView.collectLatestChange { viewModel.setQuery(it) }
//            }
//        }
//    }

//    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
//        return false
//    }

    private fun addCategory() {
        lifecycleScope.launch {
            CategoryDialogFragment.edit(parentFragmentManager, emptyGuid()).collect()
        }
    }

    private fun edit(category: Category) {
        lifecycleScope.launch {
            CategoryDialogFragment.edit(parentFragmentManager, category.id)
                .collect { _currentId = it?.id }
        }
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

    private class CategoryHolder(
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

    private class CategoriesAdapter(
        private val onContextMenuHandler: (Category) -> Unit
    ) : ListAdapter<Category, CategoryHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Category>() {
                override fun areItemsTheSame(oldItem: Category, newItem: Category) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Category, newItem: Category) =
                    oldItem.name == newItem.name
                            && oldItem.isIncome == newItem.isIncome
                            && oldItem.description == newItem.description
                            && oldItem.fullName == newItem.fullName
            }
        }

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = currentList[position]
            holder.bind(category)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return CategoryHolder(layoutInflater, parent, onContextMenuHandler)
        }
    }

    class CategoryMenuBottomSheetFragment(
        private val category: Category
    ) : BottomSheetDialogFragment() {
        var onEdit: ((Category) -> Unit)? = null
        var onDelete: ((Category) -> Unit)? = null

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
