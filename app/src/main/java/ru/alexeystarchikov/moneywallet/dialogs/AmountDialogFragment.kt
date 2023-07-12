package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.databinding.DialogCalculatorBinding
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class AmountDialogFragment : DialogFragment(), DialogInterface.OnKeyListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mCurrency: Currency? = null
    private var mAmountDialogListener: ((amount: BigDecimal) -> Unit)? = null
    private var dismissListener: (() -> Unit)? = null
    private var mIsNegative = false
    private var mSignUsage: NegativeSignUsage? = null
    private var mInitialized = false
    private val mViewModel: AmountViewModel by activityViewModels()
    private var _binding: DialogCalculatorBinding? = null
    private val binding get() = _binding!!

    fun setAmountDialogListener(listener: ((amount: BigDecimal) -> Unit)?) {
        mAmountDialogListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogCalculatorBinding.inflate(layoutInflater)

        binding.dialogCalculatorDigit0.setOnClickListener { mViewModel.inputNumber("0") }
        binding.dialogCalculatorDigit1.setOnClickListener { mViewModel.inputNumber("1") }
        binding.dialogCalculatorDigit2.setOnClickListener { mViewModel.inputNumber("2") }
        binding.dialogCalculatorDigit3.setOnClickListener { mViewModel.inputNumber("3") }
        binding.dialogCalculatorDigit4.setOnClickListener { mViewModel.inputNumber("4") }
        binding.dialogCalculatorDigit5.setOnClickListener { mViewModel.inputNumber("5") }
        binding.dialogCalculatorDigit6.setOnClickListener { mViewModel.inputNumber("6") }
        binding.dialogCalculatorDigit7.setOnClickListener { mViewModel.inputNumber("7") }
        binding.dialogCalculatorDigit8.setOnClickListener { mViewModel.inputNumber("8") }
        binding.dialogCalculatorDigit9.setOnClickListener { mViewModel.inputNumber("9") }
        binding.dialogCalculatorSeparator.setOnClickListener { mViewModel.separator() }
        binding.dialogCalculatorChangeSign.setOnClickListener { mViewModel.sign() }
        binding.dialogCalculatorClear.setOnClickListener { mViewModel.reset() }
        binding.dialogCalculatorBackspace.setOnClickListener { mViewModel.back() }
        binding.dialogCalculatorEquals.setOnClickListener { mViewModel.equals() }
        binding.dialogCalculatorAdd.setOnClickListener { mViewModel.plus() }
        binding.dialogCalculatorSubstract.setOnClickListener { mViewModel.minus() }
        binding.dialogCalculatorMultiply.setOnClickListener { mViewModel.multiply() }
        binding.dialogCalculatorDivide.setOnClickListener { mViewModel.divide() }

        mInitialized = savedInstanceState?.getBoolean("init", false) ?: false
        setupDialog(savedInstanceState ?: arguments ?: Bundle())

        return AlertDialog.Builder(requireContext())
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                mViewModel.equals()
                if (mAmountDialogListener != null) {
                    mAmountDialogListener!!.invoke(mViewModel.currentNumber)
                }
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.cancel() }
            .setOnKeyListener(this)
            .setView(binding.root)
            .create()
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        dismissListener?.invoke()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putUUID(ARG_CURRENCY_ID, mCurrency!!.id)
        outState.putBoolean(ARG_IS_NEGATIVE, mIsNegative)
        outState.putInt(ARG_SIGN_USAGE, mSignUsage!!.ordinal)
        outState.putBoolean("init", mInitialized)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onKey(dialog: DialogInterface, keyCode: Int, event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN)
            return false

        when {
            keyCode == KeyEvent.KEYCODE_8 && event.isShiftPressed ->
                mViewModel.multiply()

            keyCode == KeyEvent.KEYCODE_EQUALS && event.isShiftPressed ->
                mViewModel.plus()

            else ->
                when (keyCode) {
                    in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                        mViewModel.inputNumber((keyCode - KeyEvent.KEYCODE_0).toString())

                    in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 ->
                        mViewModel.inputNumber((keyCode - KeyEvent.KEYCODE_NUMPAD_9).toString())

                    KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_NUMPAD_EQUALS ->
                        mViewModel.equals()

                    KeyEvent.KEYCODE_PLUS ->
                        mViewModel.plus()

                    KeyEvent.KEYCODE_MINUS ->
                        mViewModel.minus()

                    KeyEvent.KEYCODE_NUMPAD_MULTIPLY ->
                        mViewModel.multiply()

                    KeyEvent.KEYCODE_SLASH, KeyEvent.KEYCODE_NUMPAD_DIVIDE ->
                        mViewModel.divide()

                    KeyEvent.KEYCODE_NUMPAD_DOT, KeyEvent.KEYCODE_NUMPAD_COMMA, KeyEvent.KEYCODE_COMMA ->
                        mViewModel.separator()

                    KeyEvent.KEYCODE_DEL ->
                        mViewModel.back()

                    KeyEvent.KEYCODE_ESCAPE ->
                        dialog.dismiss()

                    KeyEvent.KEYCODE_ENTER -> {
                        mViewModel.equals()
                        mAmountDialogListener?.invoke(mViewModel.currentNumber)
                        dialog.dismiss()
                    }

                    else -> return false
                }
        }
        return true
    }

    private val decimalSeparator: Char
        get() = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator

    private fun setupDialog(bundle: Bundle) {
        mCurrency = mDatabase
            .currencyDao[bundle.getUUID(ARG_CURRENCY_ID)]
        var amount =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                bundle.getSerializable(ARG_AMOUNT, BigDecimal::class.java)
            else
                bundle.getSerializable(ARG_AMOUNT) as? BigDecimal
        if (amount == null) amount = BigDecimal.ZERO
        mSignUsage = NegativeSignUsage.values()[bundle.getInt(ARG_SIGN_USAGE, 0)]
        mIsNegative = bundle.getBoolean(ARG_IS_NEGATIVE, amount!! < BigDecimal.ZERO)
        amount = if (mIsNegative) amount.abs().negate() else amount.abs()
        val d = String(charArrayOf(decimalSeparator))
        binding.dialogCalculatorSeparator.text = d
        binding.dialogCalculatorSeparator.isEnabled = mCurrency != null && mCurrency!!.digits > 0

        //dialogView.findViewById(R.id.dialog_calculator_change_sign).setEnabled();
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    val numberFormat = NumberFormat.getNumberInstance()
                    mViewModel.currentNumber().collect {
                        binding.dialogCalculatorAmount.text = numberFormat.format(it.toDouble())
                    }
                }
                launch {
                    mViewModel.history().collect { binding.dialogCalculatorHistory.text = it }
                }
            }
        }
        if (!mInitialized) {
            mViewModel.setup(amount, mCurrency!!, mIsNegative, mSignUsage!!)
            binding.dialogCalculatorChangeSign.isEnabled = mViewModel.canChangeSign
            mInitialized = true
        }
    }

    companion object {
        private val ARG_AMOUNT = AmountDialogFragment::class.java.name + ".AMOUNT"
        private val ARG_CURRENCY_ID = AmountDialogFragment::class.java.name + ".CURRENCY_ID"
        private val ARG_IS_NEGATIVE = AmountDialogFragment::class.java.name + ".IS_NEGATIVE"
        private val ARG_SIGN_USAGE = AmountDialogFragment::class.java.name + ".SIGN_USAGE"

        fun newInstance(
            amount: BigDecimal,
            currency: Currency,
            isNegative: Boolean,
            usage: NegativeSignUsage = NegativeSignUsage.DontCare
        ): AmountDialogFragment {
            val fragment = AmountDialogFragment()
            val args = Bundle()
            args.putSerializable(ARG_AMOUNT, amount)
            args.putUUID(ARG_CURRENCY_ID, currency.id)
            args.putBoolean(ARG_IS_NEGATIVE, isNegative)
            args.putInt(ARG_SIGN_USAGE, usage.ordinal)
            fragment.arguments = args
            return fragment
        }

        fun compute(
            fragmentManager: FragmentManager,
            amount: BigDecimal,
            currency: Currency,
            isNegative: Boolean,
            usage: NegativeSignUsage = NegativeSignUsage.DontCare
        ) = callbackFlow {
            AmountDialogFragment().apply {
                arguments = Bundle().apply {
                    putSerializable(ARG_AMOUNT, amount)
                    putUUID(ARG_CURRENCY_ID, currency.id)
                    putBoolean(ARG_IS_NEGATIVE, isNegative)
                    putInt(ARG_SIGN_USAGE, usage.ordinal)
                }
                setAmountDialogListener { trySend(it) }
                dismissListener = { close() }
                show(fragmentManager, "AmountEditDialog")
            }
            awaitClose()
        }
    }
}
