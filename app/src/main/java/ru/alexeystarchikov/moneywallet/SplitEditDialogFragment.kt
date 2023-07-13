package ru.alexeystarchikov.moneywallet

import android.app.Dialog
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.DialogSplitEditBinding
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class SplitEditDialogFragment : DialogFragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var _binding: DialogSplitEditBinding? = null
    private val binding get() = _binding!!
    private var mHasChanged = false
    private var mSplit: Split? = null
    private var mCurrency: Currency? = null
    private var mDialogListener: ((Split) -> Unit)? = null

    fun setDialogListener(listener: ((Split) -> Unit)?) {
        mDialogListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogSplitEditBinding.inflate(layoutInflater)
        val isNewSplit = arguments?.containsKey(ARG_NEW_SPLIT) == true &&
                arguments?.getBoolean(ARG_NEW_SPLIT) == true
        setupDialog(savedInstanceState ?: arguments ?: Bundle(), savedInstanceState == null)
        return AlertDialog.Builder(requireContext())
            .setTitle(if (isNewSplit) R.string.new_split_title else R.string.edit_split_title)
            .setCancelable(true)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                if (mHasChanged) {
                    mDialogListener?.invoke(mSplit!!)
                }
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
            .setView(binding.root)
            .create()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (mSplit != null) {
            if (mSplit!!.id.isNotEmpty()) {
                outState.putUUID(ARG_SPLIT_ID, mSplit!!.id)
            }
            if (mSplit!!.categoryId != null) {
                outState.putUUID(ARG_CATEGORY_ID, mSplit!!.categoryId!!)
            }
            if (mSplit!!.projectId != null) {
                outState.putUUID(ARG_PROJECT_ID, mSplit!!.projectId!!)
            }
            outState.putSerializable(ARG_AMOUNT, mSplit!!.amount)
            if (mSplit!!.memo != null && mSplit!!.memo!!.trim { it <= ' ' }.isNotEmpty()) {
                outState.putString(ARG_MEMO, mSplit!!.memo!!.trim { it <= ' ' })
            }
        }
        outState.putBoolean(FIELD_HAS_CHANGED, mHasChanged)
        outState.putUUID(ARG_CURRENCY_ID, mCurrency!!.id)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupDialog(bundle: Bundle, initial: Boolean) {
        if (bundle.containsKey(ARG_SPLIT_ID)) {
            mSplit = mDatabase.transactionDao.getSplit(bundle.getUUID(ARG_SPLIT_ID))
        }
        if (mSplit == null) {
            mSplit = Split()
        }
        mCurrency = mDatabase.currencyDao[bundle.getUUID(ARG_CURRENCY_ID)]
        if (bundle.containsKey(ARG_CATEGORY_ID)) {
            mSplit!!.categoryId = bundle.getUUID(ARG_CATEGORY_ID)
        }
        if (bundle.containsKey(ARG_PROJECT_ID)) {
            mSplit!!.projectId = bundle.getUUID(ARG_PROJECT_ID)
        }
        if (bundle.containsKey(ARG_AMOUNT)) {
            mSplit!!.amount =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    bundle.getSerializable(ARG_AMOUNT, BigDecimal::class.java)!!
                else
                    bundle.getSerializable(ARG_AMOUNT) as BigDecimal
        }
        if (bundle.containsKey(ARG_MEMO)) {
            mSplit!!.memo = bundle.getString(ARG_MEMO)
        }
        mHasChanged =
            bundle.getBoolean(FIELD_HAS_CHANGED, false) || initial && bundle.containsKey(ARG_AMOUNT)
        if (mSplit!!.categoryId != null) {
            binding.splitEditCategory.text = mDatabase.categoryDao[mSplit!!.categoryId!!]!!.fullName
        } else {
            binding.splitEditCategory.setText(R.string.EmptyText)
        }
        binding.splitEditCategory.setOnClickListener {
            val fragment = CategorySelectionDialogFragment.newInstance(mSplit!!.categoryId)
            fragment.setOnCategorySelectionDialogListener(object : CategorySelectionDialogListener {
                override fun onCategorySelected(category: Category?) {
                    binding.splitEditCategory.text = category!!.fullName
                    mSplit!!.categoryId = category.id
                    mHasChanged = true
                    if (PreferenceManager.getDefaultSharedPreferences(requireContext())
                            .getBoolean("auto_correct_amount", true)
                    ) {
                        if (category.isIncome) {
                            mSplit!!.amount = mSplit!!.amount.abs()
                        } else {
                            mSplit!!.amount = mSplit!!.amount.abs().negate()
                        }
                        updateAmount()
                    }
                }

                override fun onAccountSelected(account: Account?) {}
            })
            fragment.show(parentFragmentManager, "Category")
        }
        binding.splitEditCategoryClear.setOnClickListener {
            binding.splitEditCategory.setText(R.string.EmptyText)
            mSplit!!.categoryId = null
            mHasChanged = true
        }
        if (mSplit!!.projectId != null) {
            binding.splitEditProject.text = mDatabase.projectDao[mSplit!!.projectId!!]!!.fullName
        } else {
            binding.splitEditProject.setText(R.string.EmptyText)
        }
        binding.splitEditProject.setOnClickListener {
            val fragment = ProjectSelectionDialogFragment.newInstance(mSplit!!.projectId)
            fragment.setOnProjectSelectionDialogListener { (id, _, fullName) ->
                binding.splitEditProject.text = fullName
                mSplit!!.projectId = id
                mHasChanged = true
            }
            fragment.show(parentFragmentManager, "Project")
        }
        binding.splitEditProjectClear.setOnClickListener {
            binding.splitEditProject.setText(R.string.EmptyText)
            mSplit!!.projectId = null
            mHasChanged = true
        }
        updateAmount()
        binding.splitEditAmount.setOnClickListener {
            val category =
                if (mSplit!!.categoryId != null) mDatabase.categoryDao[mSplit!!.categoryId!!] else null
            val negative: Boolean = if (mSplit!!.amount.compareTo(BigDecimal.ZERO) == 0) {
                category == null || !category.isIncome
            } else {
                mSplit!!.amount < BigDecimal.ZERO
            }
            lifecycleScope.launch {
                AmountDialogFragment.compute(
                    requireActivity().supportFragmentManager,
                    mSplit!!.amount,
                    mCurrency!!,
                    negative
                ).collect {
                    mSplit!!.amount = it
                    updateAmount()
                    mHasChanged = true
                }
            }
        }
        binding.splitEditMemo.setText(mSplit!!.memo.removeLineBreaks())
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.splitEditMemo.textChangesFlow()
                    .distinctUntilChanged()
                    .map { it.removeLineBreaks() }
                    .filter { (mSplit!!.memo ?: "") != it }
                    .collectLatest {
                        mSplit!!.memo = it
                        mHasChanged = true
                    }
            }
        }
    }

    private fun updateAmount() {
        binding.splitEditAmount.text = mCurrency!!.amountToText(mSplit!!.amount)
    }

    companion object {
        private val ARG_SPLIT_ID = SplitEditDialogFragment::class.java.name + ".SPLIT_ID"
        private val ARG_CATEGORY_ID = SplitEditDialogFragment::class.java.name + ".CATEGORY_ID"
        private val ARG_PROJECT_ID = SplitEditDialogFragment::class.java.name + ".PROJECT_ID"
        private val ARG_AMOUNT = SplitEditDialogFragment::class.java.name + ".AMOUNT"
        private val ARG_MEMO = SplitEditDialogFragment::class.java.name + ".MEMO"
        private val ARG_CURRENCY_ID = SplitEditDialogFragment::class.java.name + ".CURRENCY_ID"
        private val ARG_NEW_SPLIT = SplitEditDialogFragment::class.java.name + ".NEW_SPLIT"
        private const val FIELD_HAS_CHANGED = "HAS_CHANGED"

        fun newInstance(split: Split?, currencyId: UUID): SplitEditDialogFragment {
            val fragment = SplitEditDialogFragment()
            val args = Bundle()
            args.putBoolean(ARG_NEW_SPLIT, split == null)
            if (split != null) {
                if (split.id.isNotEmpty()) {
                    args.putUUID(ARG_SPLIT_ID, split.id)
                }
                if (split.categoryId != null) {
                    args.putUUID(ARG_CATEGORY_ID, split.categoryId!!)
                }
                if (split.projectId != null) {
                    args.putUUID(ARG_PROJECT_ID, split.projectId!!)
                }
                args.putSerializable(ARG_AMOUNT, split.amount)
                if (split.memo != null && split.memo!!.trim { it <= ' ' }.isNotEmpty()) {
                    args.putSerializable(ARG_MEMO, split.memo!!.trim { it <= ' ' })
                }
            }
            args.putUUID(ARG_CURRENCY_ID, currencyId)
            fragment.arguments = args
            return fragment
        }

        fun newInstance(
            categoryId: UUID?, projectId: UUID?, amount: BigDecimal?,
            memo: String?, currencyId: UUID
        ): SplitEditDialogFragment {
            val fragment = SplitEditDialogFragment()
            val args = Bundle()
            args.putBoolean(ARG_NEW_SPLIT, true)
            if (categoryId != null) {
                args.putUUID(ARG_CATEGORY_ID, categoryId)
            }
            if (projectId != null) {
                args.putUUID(ARG_PROJECT_ID, projectId)
            }
            if (amount != null) {
                args.putSerializable(ARG_AMOUNT, amount)
            }
            if (memo != null && memo.trim { it <= ' ' }.isNotEmpty()) {
                args.putSerializable(ARG_MEMO, memo.trim { it <= ' ' })
            }
            args.putUUID(ARG_CURRENCY_ID, currencyId)
            fragment.arguments = args
            return fragment
        }
    }
}
