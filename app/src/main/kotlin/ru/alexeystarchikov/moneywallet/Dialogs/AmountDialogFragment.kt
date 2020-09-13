package ru.alexeystarchikov.moneywallet.Dialogs

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.OnClick
import butterknife.Unbinder
import io.reactivex.disposables.CompositeDisposable
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.ViewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.*
import javax.inject.Inject

class AmountDialogFragment : DialogFragment(), DialogInterface.OnKeyListener {
    private var mCurrency: Currency? = null
    private var mAmountDialogListener: AmountDialogListener? = null
    private var mIsNegative = false
    private var mSignUsage: NegativeSignUsage? = null
    private var mInitialized = false
    private var mViewModel: AmountViewModel? = null
    private val mDisposable = CompositeDisposable()
    private var mUnbinder: Unbinder? = null

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    interface AmountDialogListener {
        fun onAmountInput(amount: BigDecimal?)
    }

    fun setAmountDialogListener(listener: AmountDialogListener?) {
        mAmountDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(this, mViewModelFactory).get(AmountViewModel::class.java)
    }

    override fun onDestroy() {
        super.onDestroy()
        mDisposable.dispose()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        @SuppressLint("InflateParams") val view = LayoutInflater.from(context).inflate(R.layout.dialog_calculator, null, false)
        if (savedInstanceState != null) {
            mInitialized = savedInstanceState.getBoolean("init", false)
        }
        mUnbinder = ButterKnife.bind(this, view)
        setupDialog(
                (savedInstanceState ?: if (arguments != null) arguments else Bundle())!!
        )
        return AlertDialog.Builder(context)
                .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                    mViewModel!!.equals()
                    if (mAmountDialogListener != null) {
                        mAmountDialogListener!!.onAmountInput(mViewModel!!.currentNumber)
                    }
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.dismiss() }
                .setOnKeyListener(this)
                .setView(view)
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
        mUnbinder?.unbind()
        super.onDestroyView()
    }

    override fun onKey(dialog: DialogInterface, keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                mViewModel!!.inputNumber((keyCode - KeyEvent.KEYCODE_0).toString())
            in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 ->
                mViewModel!!.inputNumber((keyCode - KeyEvent.KEYCODE_NUMPAD_9).toString())
            KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_NUMPAD_EQUALS ->
                mViewModel!!.equals()
            KeyEvent.KEYCODE_PLUS ->
                mViewModel!!.plus()
            KeyEvent.KEYCODE_MINUS ->
                mViewModel!!.minus()
            KeyEvent.KEYCODE_NUMPAD_MULTIPLY ->
                mViewModel!!.multiply()
            KeyEvent.KEYCODE_NUMPAD_DIVIDE ->
                mViewModel!!.divide()
            KeyEvent.KEYCODE_NUMPAD_DOT, KeyEvent.KEYCODE_NUMPAD_COMMA, KeyEvent.KEYCODE_COMMA ->
                mViewModel!!.separator()
            KeyEvent.KEYCODE_DEL ->
                mViewModel!!.back()
            KeyEvent.KEYCODE_ESCAPE ->
                dialog.dismiss()
            KeyEvent.KEYCODE_ENTER -> {
                this.equals()
                mViewModel!!.equals()
                if (mAmountDialogListener != null) {
                    mAmountDialogListener!!.onAmountInput(mViewModel!!.currentNumber)
                }
                dialog.dismiss()
            }
            else -> return false
        }
        return true
    }

    private val decimalSeparator: Char
        get() = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator

    @BindView(R.id.dialog_calculator_amount)
    var mAmountTextView: TextView? = null

    @BindView(R.id.dialog_calculator_history)
    var mHistoryTextView: TextView? = null

    @BindView(R.id.dialog_calculator_separator)
    var mSeparatorButton: Button? = null

    @BindView(R.id.dialog_calculator_change_sign)
    var changeSignButton: Button? = null

    @OnClick(R.id.dialog_calculator_digit0, R.id.dialog_calculator_digit1, R.id.dialog_calculator_digit2, R.id.dialog_calculator_digit3, R.id.dialog_calculator_digit4, R.id.dialog_calculator_digit5, R.id.dialog_calculator_digit6, R.id.dialog_calculator_digit7, R.id.dialog_calculator_digit8, R.id.dialog_calculator_digit9)
    fun digitClick(buttonView: Button) {
        mViewModel!!.inputNumber(buttonView.tag.toString())
    }

    @OnClick(R.id.dialog_calculator_separator)
    fun separator() {
        mViewModel!!.separator()
    }

    @OnClick(R.id.dialog_calculator_change_sign)
    fun changeSign() {
        mViewModel!!.sign()
    }

    @OnClick(R.id.dialog_calculator_clear)
    fun clear() {
        mViewModel!!.reset()
    }

    @OnClick(R.id.dialog_calculator_backspace)
    fun backspace() {
        mViewModel!!.back()
    }

    @OnClick(R.id.dialog_calculator_equals)
    fun equals() {
        mViewModel!!.equals()
    }

    @OnClick(R.id.dialog_calculator_add)
    fun add() {
        mViewModel!!.plus()
    }

    @OnClick(R.id.dialog_calculator_substract)
    fun subtract() {
        mViewModel!!.minus()
    }

    @OnClick(R.id.dialog_calculator_multiply)
    fun multiply() {
        mViewModel!!.multiply()
    }

    @OnClick(R.id.dialog_calculator_devide)
    fun divide() {
        mViewModel!!.divide()
    }

    private fun setupDialog(bundle: Bundle) {
        mCurrency = mDatabase
                .currencyDao[bundle.getInt(ARG_CURRENCY_ID)]
        var amount = bundle.getSerializable(ARG_AMOUNT) as BigDecimal?
        if (amount == null) amount = BigDecimal.ZERO
        mSignUsage = NegativeSignUsage.values()[bundle.getInt(ARG_SIGN_USAGE, 0)]
        mIsNegative = bundle.getBoolean(ARG_IS_NEGATIVE, amount!! < BigDecimal.ZERO)
        amount = if (mIsNegative) amount.abs().negate() else amount.abs()
        val d = String(charArrayOf(decimalSeparator))
        mSeparatorButton!!.text = d
        mSeparatorButton!!.isEnabled = mCurrency != null && mCurrency!!.digits > 0

        //dialogView.findViewById(R.id.dialog_calculator_change_sign).setEnabled();
        mViewModel!!.currentNumber().removeObservers(this)
        mViewModel!!.currentNumber().observe(this, { text: String? -> mAmountTextView!!.text = text })
        mViewModel!!.history().removeObservers(this)
        mViewModel!!.history().observe(this, { text: String? -> mHistoryTextView!!.text = text })
        if (!mInitialized) {
            mViewModel!!.setup(amount, mCurrency!!, mIsNegative, mSignUsage!!)
            changeSignButton!!.isEnabled = mViewModel!!.canChangeSign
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