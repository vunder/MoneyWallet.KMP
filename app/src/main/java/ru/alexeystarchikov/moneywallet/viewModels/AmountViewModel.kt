package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AmountViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    var currentNumber = BigDecimal.ZERO!!
        private set

    private var mAmount: BigDecimal? = null
    private var mIsNegative = false
    private var mDigits = 0
    private var mFraction = 0
    private var mHasFraction = false
    private var mHistory = StringBuilder()
    private var mOperation = ""
    private var mStartInput = true
    private val signUsageFlow = savedStateHandle.getStateFlow("sign-usage", NegativeSignUsage.DontCare)
    private val currencyIdFlow = savedStateHandle.getStateFlow("currency-id", emptyGuid())
    private val currencyFlow = currencyIdFlow.filter { it.isNotEmpty() }
        .flatMapLatest { database.currencyRepo.byId(it) }
        .filterNotNull()

    val canChangeSignFlow = signUsageFlow.map { it == NegativeSignUsage.DontCare }
    val canHaveDecimalsFlow = currencyFlow.map { it.digits > 0 }

    //RxJava sources
    private val _currentNumberSubjectFlow = MutableStateFlow("")
    private val _historySubjectFlow = MutableStateFlow("")

    fun setup(
        amount: BigDecimal,
        currencyId: UUID,
        isNegative: Boolean,
        signUsage: NegativeSignUsage
    ) {
        mAmount = null
        savedStateHandle["sign-usage"] = signUsage
        savedStateHandle["currency-id"] = currencyId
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
        viewModelScope.launch { operation("+") }
    }

    //"Minus" operation
    fun minus() {
        viewModelScope.launch { operation("-")}
    }

    //"Multiply" operation
    fun multiply() {
        viewModelScope.launch { operation("×")}
    }

    //"Divide" operation
    fun divide() {
        viewModelScope.launch { operation("÷")}
    }

    //"Equals" operation
    fun equals() {
        viewModelScope.launch {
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

    private suspend fun operation(operation: String) {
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

    private suspend fun calculate(): Boolean {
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
                    val currency = currencyFlow.first()
                    if (mAmount!!.scale() > currency.digits) {
                        mAmount = mAmount!!.setScale(currency.digits, RoundingMode.HALF_EVEN)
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

    fun currentNumberText() = _currentNumberSubjectFlow.asStateFlow()
}
