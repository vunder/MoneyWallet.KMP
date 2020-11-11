package ru.alexeystarchikov.moneywallet

import javax.inject.Inject
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.ViewModels.CategoriesViewModel
import android.os.Bundle
import ru.alexeystarchikov.moneywallet.dagger.App
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.Dialogs.CategoryDialogFragment
import android.content.DialogInterface
import android.view.*
import android.view.View.OnCreateContextMenuListener
import android.widget.TextView
import android.view.ContextMenu.ContextMenuInfo
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsCategoriesBinding
import ru.alexeystarchikov.moneywallet.models.Category
import java.lang.Exception
import java.util.ArrayList

class CategoriesCatalogFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var viewModel: CategoriesViewModel
    private lateinit var adapter: CategoriesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(CategoriesViewModel::class.java)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        val binding = FragmentCatalogsCategoriesBinding.inflate(inflater, container, false)

        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        adapter = CategoriesAdapter()
        binding.recyclerView.adapter = adapter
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
        viewModel.categoriesTree().observe(viewLifecycleOwner, { adapter.setItems(it) })
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val position: Int
        try {
            position = adapter.position
            if (position >= 0) {
                val category = adapter.mCategories[position]
                when (item.itemId) {
                    R.id.category_item_menu_edit -> {
                        CategoryDialogFragment.edit(parentFragmentManager, category.id).subscribe()
                        return true
                    }
                    R.id.category_item_menu_delete -> {
                        AlertDialog.Builder(requireContext())
                                .setTitle(R.string.category_delete_title)
                                .setMessage(getString(R.string.category_delete_message, category.name))
                                .setNegativeButton(R.string.dialog_no, null)
                                .setPositiveButton(R.string.category_delete) { _: DialogInterface?, _: Int -> viewModel.delete(category) }
                                .setCancelable(true)
                                .show()
                        return true
                    }
                }
            }
        } catch (ignored: Exception) {
        }
        return super.onContextItemSelected(item)
    }

    private fun addCategory() {
        CategoryDialogFragment.edit(parentFragmentManager, 0).subscribe()
    }

    private inner class CategoryHolder(inflater: LayoutInflater, parent: ViewGroup?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_category, parent, false)), OnCreateContextMenuListener {
        private val mNameTextView: TextView
        private val mTypeTextView: TextView

        fun bind(category: Category) {
            mNameTextView.text = category.name
            mTypeTextView.setText(if (category.isIncome) R.string.category_type_income_short else R.string.category_type_expense_short)
            mTypeTextView.setTextColor(ContextCompat.getColor(itemView.context, (if (category.isIncome) R.color.amountPositive else R.color.amountNegative)))
        }

        override fun onCreateContextMenu(contextMenu: ContextMenu, view: View, contextMenuInfo: ContextMenuInfo) {
            activity?.menuInflater?.inflate(R.menu.context_menu_category_item, contextMenu)
        }

        init {
            itemView.setOnCreateContextMenuListener(this)
            mNameTextView = itemView.findViewById(R.id.category_name)
            mTypeTextView = itemView.findViewById(R.id.category_type)
        }
    }

    private inner class CategoriesAdapter : RecyclerView.Adapter<CategoryHolder>() {
        val mCategories: MutableList<Category> = ArrayList()
        var position = 0
        override fun getItemCount(): Int {
            return mCategories.size
        }

        override fun onBindViewHolder(holder: CategoryHolder, position: Int) {
            val category = mCategories[position]
            holder.bind(category)
            holder.itemView.setOnLongClickListener {
                this.position = holder.bindingAdapterPosition
                false
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryHolder {
            val layoutInflater = LayoutInflater.from(context)
            return CategoryHolder(layoutInflater, parent)
        }

        fun setItems(categories: List<Category>?) {
//            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(categories, mCategories));
//            diffResult.dispatchUpdatesTo(this);
            mCategories.clear()
            mCategories.addAll(categories!!)
            notifyDataSetChanged()
        } //        private class MyDiffCallback extends DiffUtil.Callback {
        //
        //            List<Category> mOldItems;
        //            List<Category> mNewItems;
        //
        //            MyDiffCallback(List<Category> newPersons, List<Category> oldPersons) {
        //                this.mNewItems = newPersons;
        //                this.mOldItems = oldPersons;
        //            }
        //
        //            @Override
        //            public int getOldListSize() {
        //                return mOldItems != null ? mOldItems.size() : 0;
        //            }
        //
        //            @Override
        //            public int getNewListSize() {
        //                return mNewItems != null ? mNewItems.size() : 0;
        //            }
        //
        //            @Override
        //            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        //                return mOldItems.get(oldItemPosition).getId() == mNewItems.get(newItemPosition).getId();
        //            }
        //
        //            @Override
        //            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        //                return mOldItems.get(oldItemPosition).getFullName()
        //                        .equals(mNewItems.get(newItemPosition).getFullName());
        //            }
        //
        //            @Nullable
        //            @Override
        //            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
        //                //you can return particular field for changed item.
        //                return super.getChangePayload(oldItemPosition, newItemPosition);
        //            }
        //
        //        }
    }

    companion object {
        fun newInstance(): CategoriesCatalogFragment {
            val fragment = CategoriesCatalogFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
