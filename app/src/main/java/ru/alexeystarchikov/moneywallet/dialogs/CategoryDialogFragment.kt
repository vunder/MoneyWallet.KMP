package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Activity
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.MaybeEmitter
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.annotations.Contract
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogCategoryBinding
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper.getFullName
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class CategoryDialogFragment : DialogFragment() {
    private var mListener: ((Category?) -> Unit)? = null

    private fun setOnCategoryDialogListener(listener: ((Category?) -> Unit)?) {
        mListener = listener
    }

    private fun raiseCategory(category: Category?) {
        mListener?.invoke(category)
    }

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    private var mId = emptyGuid()
    private var mViewModel: CategoriesViewModel? = null
    private var _binding: DialogCategoryBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(
            requireActivity(),
            mViewModelFactory
        )[CategoriesViewModel::class.java]
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogCategoryBinding.inflate(LayoutInflater.from(context))

        mId = arguments?.getUUID(ARG_CATEGORY_ID) ?: emptyGuid()
        setupDialog()
        if (mId.isNotEmpty()) {
            val category = mDatabase.categoryDao[mId]
            binding.categoryName.setText(category!!.name)
            binding.categoryDescription.setText(category.description)
            if (category.parentId == null) {
                if (category.isIncome) {
                    binding.categoryTypeIncome.isChecked = true
                } else {
                    binding.categoryTypeExpense.isChecked = true
                }
            } else {
                binding.categoryTypeSubcategoryOf.isChecked = true
            }
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(false)
            .setPositiveButton(R.string.dialog_save, null)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setTitle(if (mId.isNotEmpty()) R.string.category_edit_category else R.string.category_new_category)
            .setView(binding.root)
            .create()
        dialog.setOnShowListener { dialogInterface: DialogInterface ->
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                raiseCategory(null)
                dialogInterface.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val category = saveCategory()
                if (category != null) {
                    raiseCategory(category)
                    dialogInterface.dismiss()
                }
            }
        }
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        raiseCategory(null)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupDialog() {
        binding.categoryParentCategory.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    binding.categoryTypeGroupLayout.error = null
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                }
            }
        lifecycleScope.launchWhenStarted {
            binding.categoryName.textChangesFlow()
                .collectLatest { binding.categoryName.error = null }
        }
        binding.categoryParentCategory.isEnabled = false
        binding.categoryTypeIncome.setOnCheckedChangeListener { _: CompoundButton?, checked: Boolean ->
            if (checked) {
                binding.categoryParentCategory.isEnabled = false
                binding.categoryTypeIncome.error = null
                binding.categoryTypeExpense.error = null
                binding.categoryTypeGroupLayout.error = null
            }
        }
        binding.categoryTypeExpense.setOnCheckedChangeListener { _: CompoundButton?, checked: Boolean ->
            if (checked) {
                binding.categoryParentCategory.isEnabled = false
                binding.categoryTypeIncome.error = null
                binding.categoryTypeExpense.error = null
                binding.categoryTypeGroupLayout.error = null
            }
        }
        binding.categoryTypeSubcategoryOf.setOnCheckedChangeListener { _: CompoundButton?, checked: Boolean ->
            if (checked) {
                binding.categoryParentCategory.isEnabled = true
                binding.categoryTypeIncome.error = null
                binding.categoryTypeExpense.error = null
                binding.categoryTypeGroupLayout.error = null
            }
        }
        lifecycleScope.launchWhenStarted {
            mViewModel!!.categoriesTree.collect { categories ->
                val adapter = CategoryAdapter(
                    requireActivity(),
                    R.layout.list_item_simple_category,
                    R.id.category_name,
                    categories
                )
                binding.categoryParentCategory.adapter = adapter
                binding.categoryParentCategory.isSelected = false
                if (mId.isNotEmpty()) {
                    var category = mDatabase.categoryDao[mId]
                    if (category?.parentId != null) {
                        category = mDatabase.categoryDao[category.parentId]
                        if (category != null) {
                            binding.categoryParentCategory.setSelection(
                                categories.indexOf(
                                    category
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    @Contract(pure = true)
    private fun saveCategory(): Category? {
        val name = binding.categoryName.text?.toString()
        if (name.isNullOrBlank()) {
            binding.categoryName.error = getString(R.string.category_name_empty_error)
            return null
        } else {
            binding.categoryName.error = null
        }
        val description = binding.categoryDescription.text?.toString()
        val isIncome: Boolean
        var parentCategory: Category? = null
        when {
            binding.categoryTypeIncome.isChecked -> {
                isIncome = true
            }
            binding.categoryTypeExpense.isChecked -> {
                isIncome = false
            }
            binding.categoryTypeSubcategoryOf.isChecked -> {
                parentCategory = binding.categoryParentCategory.selectedItem as? Category
                if (parentCategory!!.id == mId) {
                    binding.categoryTypeGroupLayout.error =
                        getString(R.string.category_same_subcategory_error)
                    return null
                } else {
                    binding.categoryTypeGroupLayout.error = null
                }
                isIncome = parentCategory.isIncome
            }
            else -> {
                binding.categoryTypeIncome.error = "Set any type!!!"
                binding.categoryTypeExpense.error = "Set any type!!!"
                binding.categoryTypeGroupLayout.error = "Set any type!!!"
                return null
            }
        }
        val category = if (mId.isNotEmpty()) {
            mDatabase.categoryDao[mId]
        } else {
            Category(name, isIncome, parentCategory)
        }
        category?.name = name
        if (parentCategory != null) {
            val allCategories = mDatabase.categoryDao.all()
            category?.fullName = getFullName(category!!, allCategories)
            category.parentId = parentCategory.id
        } else {
            category?.fullName = name
            category?.parentId = null
        }
        category?.description = if (description.isNullOrBlank())
            null
        else
            description
        if (mId.isNotEmpty()) {
            mViewModel?.update(category!!)
        } else {
            mDatabase.categoryDao.add(category!!)
        }
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Category", category)
        )
        return category
    }

    private inner class CategoryAdapter(
        context: Activity,
        resourceId: Int,
        textViewId: Int,
        list: List<Category?>?
    ) : ArrayAdapter<Category?>(context, resourceId, textViewId, list!!) {
        private val mInflater: LayoutInflater = context.layoutInflater

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            return getRowView(position, convertView, parent, true)
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
            return getRowView(position, convertView, parent, false)
        }

        private fun getRowView(
            position: Int,
            convertView: View?,
            parent: ViewGroup,
            fullName: Boolean
        ): View {
            var view = convertView
            val holder: Holder
            if (view == null) {
                view = mInflater.inflate(
                    R.layout.list_item_simple_category_with_margins,
                    parent,
                    false
                )
                holder = Holder()
                holder.nameTextView = view.findViewById(R.id.category_name)
                holder.typeTextView = view.findViewById(R.id.category_type)
                view.tag = holder
            } else {
                holder = view.tag as Holder
            }
            val category = getItem(position)
            if (category != null) {
                if (fullName) {
                    holder.nameTextView!!.text = category.fullName
                } else {
                    holder.nameTextView!!.text = category.name
                }
                holder.typeTextView!!.setText(if (category.isIncome) R.string.category_type_income_short else R.string.category_type_expense_short)
                holder.typeTextView!!.setTextColor(
                    ContextCompat.getColor(
                        view!!.context,
                        if (category.isIncome) R.color.amountPositive else R.color.amountNegative
                    )
                )
            }
            return view!!
        }

        private inner class Holder {
            var nameTextView: TextView? = null
            var typeTextView: TextView? = null
        }

    }

    companion object {
        private val ARG_CATEGORY_ID = CategoryDialogFragment::class.java.name + ".CATEGORY_ID"

        fun edit(fragmentManager: FragmentManager?, categoryId: UUID): Maybe<Category> {
            return Maybe.create { source: MaybeEmitter<Category> ->
                CategoryDialogFragment().apply {
                    arguments = Bundle().apply {
                        putUUID(ARG_CATEGORY_ID, categoryId)
                    }
                    setOnCategoryDialogListener { category ->
                        if (category != null) {
                            source.onSuccess(category)
                        } else {
                            source.onComplete()
                        }
                    }
                    show(fragmentManager!!, "CategoryEditDialog" + Date().time)
                }
            }
        }
    }
}
