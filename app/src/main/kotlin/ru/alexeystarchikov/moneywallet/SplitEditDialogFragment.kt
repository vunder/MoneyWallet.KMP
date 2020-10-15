package ru.alexeystarchikov.moneywallet

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceManager
import io.reactivex.rxjava3.disposables.CompositeDisposable
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment.Companion.newInstance
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView
import ru.alexeystarchikov.moneywallet.databinding.DialogSplitEditBinding
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Split
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class SplitEditDialogFragment : DialogFragment() {
    private var mHasChanged = false
    private var mSplit: Split? = null
    private var mCurrency: Currency? = null
    private val mDisposable = CompositeDisposable()

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase
    private var binding: DialogSplitEditBinding? = null

    interface SplitEditDialogListener {
        fun onSplitEdit(split: Split?)
    }

    private var mDialogListener: SplitEditDialogListener? = null
    fun setDialogListener(listener: SplitEditDialogListener?) {
        mDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
//        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_split_edit, null, false);
        binding = DialogSplitEditBinding.inflate(LayoutInflater.from(context))
        val isNewSplit = arguments?.containsKey(ARG_NEW_SPLIT) == true &&
                arguments?.getBoolean(ARG_NEW_SPLIT) == true
        var bundle = savedInstanceState
        if (bundle == null) {
            bundle = arguments
        }
        if (bundle == null) {
            bundle = Bundle()
        }
        setupDialog(bundle, savedInstanceState == null)
        return AlertDialog.Builder(context)
                .setTitle(if (isNewSplit) R.string.new_split_title else R.string.edit_split_title)
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                    if (mDialogListener != null && mHasChanged) {
                        mDialogListener!!.onSplitEdit(mSplit)
                    }
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
                .setView(binding!!.root)
                .create()
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (mSplit != null) {
            if (mSplit!!.id > 0) {
                outState.putInt(ARG_SPLIT_ID, mSplit!!.id)
            }
            if (mSplit!!.categoryId != null) {
                outState.putInt(ARG_CATEGORY_ID, mSplit!!.categoryId!!)
            }
            if (mSplit!!.projectId != null) {
                outState.putInt(ARG_PROJECT_ID, mSplit!!.projectId!!)
            }
            outState.putSerializable(ARG_AMOUNT, mSplit!!.amount)
            if (mSplit!!.memo != null && mSplit!!.memo!!.trim { it <= ' ' }.isNotEmpty()) {
                outState.putString(ARG_MEMO, mSplit!!.memo!!.trim { it <= ' ' })
            }
        }
        outState.putBoolean(FIELD_HAS_CHANGED, mHasChanged)
        outState.putInt(ARG_CURRENCY_ID, mCurrency!!.id)
    }

    override fun onDestroy() {
        super.onDestroy()
        mDisposable.dispose()
    }

    private fun setupDialog(bundle: Bundle, initial: Boolean) {
        if (bundle.containsKey(ARG_SPLIT_ID)) {
            mSplit = mDatabase.transactionDao.getSplit(bundle.getInt(ARG_SPLIT_ID))
        }
        if (mSplit == null) {
            mSplit = Split()
        }
        mCurrency = mDatabase.currencyDao[bundle.getInt(ARG_CURRENCY_ID)]
        if (bundle.containsKey(ARG_CATEGORY_ID)) {
            mSplit!!.categoryId = bundle.getInt(ARG_CATEGORY_ID)
        }
        if (bundle.containsKey(ARG_PROJECT_ID)) {
            mSplit!!.projectId = bundle.getInt(ARG_PROJECT_ID)
        }
        if (bundle.containsKey(ARG_AMOUNT)) {
            mSplit!!.amount = (Objects.requireNonNull(bundle.getSerializable(ARG_AMOUNT)) as BigDecimal?)!!
        }
        if (bundle.containsKey(ARG_MEMO)) {
            mSplit!!.memo = bundle.getString(ARG_MEMO)
        }
        mHasChanged = bundle.getBoolean(FIELD_HAS_CHANGED, false) || initial && bundle.containsKey(ARG_AMOUNT)
        if (mSplit!!.categoryId != null) {
            binding!!.splitEditCategory.text = mDatabase.categoryDao[mSplit!!.categoryId!!]!!.fullName
        } else {
            binding!!.splitEditCategory.setText(R.string.EmptyText)
        }
        binding!!.splitEditCategory.setOnClickListener {
            val fragment = newInstance(mSplit!!.categoryId)
            fragment.setOnCategorySelectionDialogListener(object : CategorySelectionDialogListener {
                override fun onCategorySelected(category: Category?) {
                    binding!!.splitEditCategory.text = category!!.fullName
                    mSplit!!.categoryId = category.id
                    mHasChanged = true
                    if (context != null && PreferenceManager.getDefaultSharedPreferences(context)
                                    .getBoolean("auto_correct_amount", true)) {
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
        binding!!.splitEditCategoryClear.setOnClickListener {
            binding!!.splitEditCategory.setText(R.string.EmptyText)
            mSplit!!.categoryId = null
            mHasChanged = true
        }
        if (mSplit!!.projectId != null) {
            binding!!.splitEditProject.text = mDatabase.projectDao[mSplit!!.projectId!!]!!.fullName
        } else {
            binding!!.splitEditProject.setText(R.string.EmptyText)
        }
        binding!!.splitEditProject.setOnClickListener {
            val fragment = ProjectSelectionDialogFragment.newInstance(mSplit!!.projectId)
            fragment.setOnProjectSelectionDialogListener { (id, _, fullName) ->
                binding!!.splitEditProject.text = fullName
                mSplit!!.projectId = id
                mHasChanged = true
            }
            fragment.show(parentFragmentManager, "Project")
        }
        binding!!.splitEditProjectClear.setOnClickListener {
            binding!!.splitEditProject.setText(R.string.EmptyText)
            mSplit!!.projectId = null
            mHasChanged = true
        }
        updateAmount()
        binding!!.splitEditAmount.setOnClickListener {
            val category = if (mSplit!!.categoryId != null) mDatabase.categoryDao[mSplit!!.categoryId!!] else null
            val negative: Boolean
            negative = if (mSplit!!.amount.compareTo(BigDecimal.ZERO) == 0) {
                category == null || !category.isIncome
            } else {
                mSplit!!.amount < BigDecimal.ZERO
            }
            val dialog = AmountDialogFragment.newInstance(mSplit!!.amount, mCurrency!!, negative)
            dialog.setAmountDialogListener(object : AmountDialogFragment.AmountDialogListener {
                override fun onAmountInput(amount: BigDecimal) {
                    mSplit!!.amount = amount
                    updateAmount()
                    mHasChanged = true
                }
            })
            if (activity != null) {
                dialog.show(requireActivity().supportFragmentManager, "AmountEditDialog")
            }
        }
        binding!!.splitEditMemo.setText(mSplit!!.memo)
        mDisposable.add(RxTextView.textChanges(binding!!.splitEditMemo).distinctUntilChanged().subscribe { text: String? ->
            if (StringUtils.textChanged(binding!!.splitEditMemo.text, text)) {
                mSplit!!.memo = text
                mHasChanged = true
            }
        })
    }

    private fun updateAmount() {
        binding!!.splitEditAmount.text = mCurrency!!.amountToText(mSplit!!.amount)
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
        fun newInstance(split: Split?, currencyId: Int): SplitEditDialogFragment {
            val fragment = SplitEditDialogFragment()
            val args = Bundle()
            args.putBoolean(ARG_NEW_SPLIT, split == null)
            if (split != null) {
                if (split.id > 0) {
                    args.putInt(ARG_SPLIT_ID, split.id)
                }
                if (split.categoryId != null) {
                    args.putInt(ARG_CATEGORY_ID, split.categoryId!!)
                }
                if (split.projectId != null) {
                    args.putInt(ARG_PROJECT_ID, split.projectId!!)
                }
                args.putSerializable(ARG_AMOUNT, split.amount)
                if (split.memo != null && split.memo!!.trim { it <= ' ' }.isNotEmpty()) {
                    args.putSerializable(ARG_MEMO, split.memo!!.trim { it <= ' ' })
                }
            }
            args.putInt(ARG_CURRENCY_ID, currencyId)
            fragment.arguments = args
            return fragment
        }

        fun newInstance(categoryId: Int?, projectId: Int?, amount: BigDecimal?,
                        memo: String?, currencyId: Int): SplitEditDialogFragment {
            val fragment = SplitEditDialogFragment()
            val args = Bundle()
            args.putBoolean(ARG_NEW_SPLIT, true)
            if (categoryId != null) {
                args.putInt(ARG_CATEGORY_ID, categoryId)
            }
            if (projectId != null) {
                args.putInt(ARG_PROJECT_ID, projectId)
            }
            if (amount != null) {
                args.putSerializable(ARG_AMOUNT, amount)
            }
            if (memo != null && memo.trim { it <= ' ' }.isNotEmpty()) {
                args.putSerializable(ARG_MEMO, memo.trim { it <= ' ' })
            }
            args.putInt(ARG_CURRENCY_ID, currencyId)
            fragment.arguments = args
            return fragment
        }
    }
}