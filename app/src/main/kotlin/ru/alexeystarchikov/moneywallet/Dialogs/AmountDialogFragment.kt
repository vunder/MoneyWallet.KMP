package ru.alexeystarchikov.moneywallet.Dialogs

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import io.reactivex.rxjava3.core.Observable
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.ViewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.databinding.DialogCalculatorBinding
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.*
import javax.inject.Inject

class AmountDialogFragment : DialogFragment(), DialogInterface.OnKeyListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var mCurrency: Currency? = null
    private var mAmountDialogListener: ((amount: BigDecimal) -> Unit)? = null
    private var mIsNegative = false
    private var mSignUsage: NegativeSignUsage? = null
    private var mInitialized = false
    private var mViewModel: AmountViewModel? = null
    private var _binding: DialogCalculatorBinding? = null
    private val binding get() = _binding!!

    fun setAmountDialogListener(listener: ((amount: BigDecimal) -> Unit)?) {
        mAmountDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(this, mViewModelFactory).get(AmountViewModel::class.java)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogCalculatorBinding.inflate(LayoutInflater.from(context))

        Observable.merge(
                Observable.merge(
                        RxView.clickEvents(binding.dialogCalculatorDigit0),
                        RxView.clickEvents(binding.dialogCalculatorDigit1),
                        RxView.clickEvents(binding.dialogCalculatorDigit2),
                        RxView.clickEvents(binding.dialogCalculatorDigit3)
                ),
                Observable.merge(
                        RxView.clickEvents(binding.dialogCalculatorDigit4),
                        RxView.clickEvents(binding.dialogCalculatorDigit5),
                        RxView.clickEvents(binding.dialogCalculatorDigit6),
                        RxView.clickEvents(binding.dialogCalculatorDigit7)
                ),
                Observable.merge(
                        RxView.clickEvents(binding.dialogCalculatorDigit8),
                        RxView.clickEvents(binding.dialogCalculatorDigit9)
                )
        )
                .doOnNext { mViewModel?.inputNumber(it.tag.toString()) }
                .subscribe()

        RxView.clickEvents(binding.dialogCalculatorSeparator)
                .doOnNext { mViewModel?.separator() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorChangeSign)
                .doOnNext { mViewModel?.sign() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorClear)
                .doOnNext { mViewModel?.reset() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorBackspace)
                .doOnNext { mViewModel?.back() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorEquals)
                .doOnNext { mViewModel?.equals() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorAdd)
                .doOnNext { mViewModel?.plus() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorSubstract)
                .doOnNext { mViewModel?.minus() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorMultiply)
                .doOnNext { mViewModel?.multiply() }
                .subscribe()
        RxView.clickEvents(binding.dialogCalculatorDivide)
                .doOnNext { mViewModel?.divide() }
                .subscribe()

        if (savedInstanceState != null) {
            mInitialized = savedInstanceState.getBoolean("init", false)
        }
        setupDialog(
                (savedInstanceState ?: if (arguments != null) arguments else Bundle())!!
        )
        return AlertDialog.Builder(context)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                    mViewModel!!.equals()
                    if (mAmountDialogListener != null) {
                        mAmountDialogListener!!.invoke(mViewModel!!.currentNumber)
                    }
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
                .setOnKeyListener(this)
                .setView(binding.root)
                .create()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(ARG_CURRENCY_ID, mCurrency!!.id)
        outState.putBoolean(ARG_IS_NEGATIVE, mIsNegative)
        outState.putInt(ARG_SIGN_USAGE, mSignUsage!!.ordinal)
        outState.putBoolean("init", mInitialized)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onKey(dialog: DialogInterface, keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                mViewModel?.inputNumber((keyCode - KeyEvent.KEYCODE_0).toString())
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 ->
                mViewModel?.inputNumber((keyCode - KeyEvent.KEYCODE_NUMPAD_9).toString())
            KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_NUMPAD_EQUALS ->
                mViewModel?.equals()
            KeyEvent.KEYCODE_PLUS ->
                mViewModel?.plus()
            KeyEvent.KEYCODE_MINUS ->
                mViewModel?.minus()
            KeyEvent.KEYCODE_NUMPAD_MULTIPLY ->
                mViewModel?.multiply()
            KeyEvent.KEYCODE_NUMPAD_DIVIDE ->
                mViewModel?.divide()
            KeyEvent.KEYCODE_NUMPAD_DOT, KeyEvent.KEYCODE_NUMPAD_COMMA, KeyEvent.KEYCODE_COMMA ->
                mViewModel?.separator()
            KeyEvent.KEYCODE_DEL ->
                mViewModel?.back()
            KeyEvent.KEYCODE_ESCAPE ->
                dialog.dismiss()
            KeyEvent.KEYCODE_ENTER -> {
                mViewModel?.equals()
                mAmountDialogListener?.invoke(mViewModel!!.currentNumber)
                dialog.dismiss()
            }
            else -> return false
        }
        return true
    }

    private val decimalSeparator: Char
        get() = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator

    private fun setupDialog(bundle: Bundle) {
        mCurrency = mDatabase
                .currencyDao[bundle.getInt(ARG_CURRENCY_ID)]
        var amount = bundle.getSerializable(ARG_AMOUNT) as BigDecimal?
        if (amount == null) amount = BigDecimal.ZERO
        mSignUsage = NegativeSignUsage.values()[bundle.getInt(ARG_SIGN_USAGE, 0)]
        mIsNegative = bundle.getBoolean(ARG_IS_NEGATIVE, amount!! < BigDecimal.ZERO)
        amount = if (mIsNegative) amount.abs().negate() else amount.abs()
        val d = String(charArrayOf(decimalSeparator))
        binding.dialogCalculatorSeparator.text = d
        binding.dialogCalculatorSeparator.isEnabled = mCurrency != null && mCurrency!!.digits > 0

        //dialogView.findViewById(R.id.dialog_calculator_change_sign).setEnabled();
        mViewModel!!.currentNumber().removeObservers(this)
        mViewModel!!.currentNumber().observe(this, { text: String? -> binding.dialogCalculatorAmount.text = text })
        mViewModel!!.history().removeObservers(this)
        mViewModel!!.history().observe(this, { text: String? -> binding.dialogCalculatorHistory.text = text })
        if (!mInitialized) {
            mViewModel!!.setup(amount, mCurrency!!, mIsNegative, mSignUsage!!)
            binding.dialogCalculatorChangeSign.isEnabled = mViewModel!!.canChangeSign
            mInitialized = true
        }
    }

    companion object {
        private val ARG_AMOUNT = AmountDialogFragment::class.java.name + ".AMOUNT"
        private val ARG_CURRENCY_ID = AmountDialogFragment::class.java.name + ".CURRENCY_ID"
        private val ARG_IS_NEGATIVE = AmountDialogFragment::class.java.name + ".IS_NEGATIVE"
        private val ARG_SIGN_USAGE = AmountDialogFragment::class.java.name + ".SIGN_USAGE"

        @JvmOverloads
        fun newInstance(amount: BigDecimal,
                        currency: Currency,
                        isNegative: Boolean,
                        usage: NegativeSignUsage = NegativeSignUsage.DontCare): AmountDialogFragment {
            val fragment = AmountDialogFragment()
            val args = Bundle()
            args.putSerializable(ARG_AMOUNT, amount)
            args.putInt(ARG_CURRENCY_ID, currency.id)
            args.putBoolean(ARG_IS_NEGATIVE, isNegative)
            args.putInt(ARG_SIGN_USAGE, usage.ordinal)
            fragment.arguments = args
            return fragment
        }
    }
}
