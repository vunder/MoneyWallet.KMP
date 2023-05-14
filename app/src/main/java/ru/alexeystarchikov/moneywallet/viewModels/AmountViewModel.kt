package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import javax.inject.Inject

@HiltViewModel
class AmountViewModel @Inject constructor() : ViewModel() {
    var currentNumber = BigDecimal.ZERO!!
        private set

    val canChangeSign: Boolean
        get() = signUsage == NegativeSignUsage.DontCare

    private var mAmount: BigDecimal? = null
    private var mCurrency: Currency? = null
    private var mIsNegative = false
    private var mDigits = 0
    private var mFraction = 0
    private var mHasFraction = false
    private var mHistory = StringBuilder()
    private var mOperation = ""
    private var mStartInput = true
    private var signUsage: NegativeSignUsage = NegativeSignUsage.DontCare

    //RxJava sources
    private val _currentNumberSubjectFlow = MutableStateFlow("")
    private val _historySubjectFlow = MutableStateFlow("")

    fun setup(
        amount: BigDecimal,
        currency: Currency,
        isNegative: Boolean,
        signUsage: NegativeSignUsage
    ) {
        mAmount = null
        mCurrency = currency
        this.signUsage = signUsage
        mIsNegative = isNegative || amount < BigDecimal.ZERO
        currentNumber = amount
        if (amount.compareTo(BigDecimal.ZERO) != 0) {
            mDigits = currentNumber.unscaledValue().toString().length
            mFraction = currentNumber.scale()
        } else {
            mDigits = 0
            mFraction = 0
        }
        mHasFraction = mFraction > 0
        mHistory = StringBuilder()
        mOperation = ""
        mStartInput = true
        raiseCurrentNumber()
        raiseHistory()
    }

    fun inputNumber(digit: String) {
        if (mStartInput) {
            currentNumber = BigDecimal.ZERO
            mDigits = 0
            mFraction = 0
            mHasFraction = false
            mStartInput = false
            if (mHistory.isNotEmpty()) {
                mIsNegative = false
            }
        }
        val number = digit.toInt()
        if (mDigits > 0) {
            currentNumber = BigDecimal(currentNumber.unscaledValue()).multiply(BigDecimal.TEN)
        }
        if (mDigits > 0 || number != 0) ++mDigits
        if (number != 0) {
            currentNumber =
                if (mIsNegative) currentNumber.subtract(BigDecimal.valueOf(number.toLong())) else currentNumber.add(
                    BigDecimal.valueOf(number.toLong())
                )
        }
        if (mHasFraction) {
            ++mFraction
            currentNumber = BigDecimal.valueOf(currentNumber.toLong(), mFraction)
        }
        raiseCurrentNumber()
    }

    fun separator() {
        if (!mHasFraction) {
            mHasFraction = true
            if ( /*!StringUtils.isEmpty(mOperation) &&*/mStartInput) {
                mStartInput = false
                currentNumber = BigDecimal.ZERO
                if (mHistory.isNotEmpty()) {
                    mIsNegative = false
                }
                raiseCurrentNumber()
            }
        }
    }

    //"Backspace" operation
    fun back() {
        if ((!mStartInput || mOperation.isBlank()) && mDigits > 0) {
            mStartInput = false
            --mDigits
            if (mHasFraction) {
                if (mFraction > 0) {
                    currentNumber = BigDecimal(
                        currentNumber.unscaledValue().divide(BigInteger.TEN),
                        --mFraction
                    )
                } else {
                    currentNumber = BigDecimal(currentNumber.unscaledValue().divide(BigInteger.TEN))
                    mHasFraction = false
                }
            } else {
                currentNumber = BigDecimal(currentNumber.unscaledValue().divide(BigInteger.TEN))
            }
            raiseCurrentNumber()
        }
    }

    //"Plus" operation
    fun plus() {
        operation("+")
    }

    //"Minus" operation
    fun minus() {
        operation("-")
    }

    //"Multiply" operation
    fun multiply() {
        operation("×")
    }

    //"Divide" operation
    fun divide() {
        operation("÷")
    }

    //"Equals" operation
    fun equals() {
        if (calculate()) {
            currentNumber = mAmount!!
            mAmount = null
            mDigits = currentNumber.unscaledValue().toString().length
            mFraction = currentNumber.scale()
            mHasFraction = mFraction > 0
            mHistory = StringBuilder()
            mStartInput = true
            raiseCurrentNumber()
            raiseHistory()
        }
    }

    //"Change sign" operation
    fun sign() {
        mIsNegative = !mIsNegative
        currentNumber = currentNumber.negate()
        raiseCurrentNumber()
    }

    //"Clear" operation
    fun reset() {
        mAmount = null
        currentNumber = BigDecimal.ZERO
        mDigits = 0
        mFraction = 0
        mHasFraction = false
        mStartInput = true
        mHistory = StringBuilder()
        mOperation = ""
        raiseCurrentNumber()
        raiseHistory()
    }

    private fun operation(operation: String) {
        if (mAmount != null) {
            if (!mStartInput && !calculate())
                return
        } else {
            mAmount = currentNumber
        }
        if (mOperation.isNotBlank()) {
            //Already pressed some operation. Just replacing it
            mHistory.delete(mHistory.length - 3, mHistory.length)
        } else {
            //There were no operations
            mHistory.append(currentNumber)
        }
        currentNumber = mAmount!!
        mHistory.append(" ").append(operation).append(" ")
        mOperation = operation
        mStartInput = true
        raiseCurrentNumber()
        raiseHistory()
    }

    private fun calculate(): Boolean {
        if (mOperation.isNotBlank()) {
            when (mOperation) {
                "+" -> mAmount = mAmount!!.add(currentNumber)
                "-" -> mAmount = mAmount!!.subtract(currentNumber)
                "×" -> mAmount = mAmount!!.multiply(currentNumber)
                "÷" -> {
                    if (currentNumber.compareTo(BigDecimal.ZERO) == 0) {
                        return false
                    }
                    mAmount = mAmount!!.divide(currentNumber, MathContext.DECIMAL128)
                    if (mAmount!!.scale() > mCurrency!!.digits) {
                        mAmount = mAmount!!.setScale(mCurrency!!.digits, RoundingMode.HALF_EVEN)
                    }
                }
            }
            mOperation = ""
            return true
        }
        return false
    }

    private fun raiseHistory() {
        _historySubjectFlow.update { mHistory.toString() }
    }

    fun history() = _historySubjectFlow.asStateFlow()

    val history: String
        get() = mHistory.toString()

    private fun raiseCurrentNumber() {
        _currentNumberSubjectFlow.update { currentNumber.toString() }
    }

    fun currentNumber() = _currentNumberSubjectFlow.asStateFlow()
}
