package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.helpers.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

class AmountViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _currentNumber = savedStateHandle.getStateFlow("current-number", "")
    val currentNumber = _currentNumber.map { it.convertToBigDecimal().toString() }

    val history = savedStateHandle.getStateFlow("history", "")

    private fun setCurrentNumber(value: BigDecimal) =
        savedStateHandle.set("current-number", value.convertToString())

    private fun setHistory(value: String) = savedStateHandle.set("history", value)
    private fun getHistory(): String = savedStateHandle["history"] ?: ""
    private fun setOperation(value: String) = savedStateHandle.set("operation", value)
    private fun getOperation(): String = savedStateHandle["operation"] ?: ""
    private fun setAmount(value: BigDecimal?) =
        savedStateHandle.set("amount", value?.convertToString())

    private fun getAmount(): BigDecimal? =
        savedStateHandle.get<String>("amount")?.convertToBigDecimal()

    private fun setHasDecimalSeparator(value: Boolean) =
        savedStateHandle.set("has-decimal-separator", value)

    private fun hasDecimalSeparator(): Boolean =
        savedStateHandle.get<Boolean>("has-decimal-separator") ?: false

    private fun setDecimalPoints(value: Int) = savedStateHandle.set("decimal-points", value)
    private fun getDecimalPoints(): Int = savedStateHandle.get<Int>("decimal-points") ?: 0
    private fun setDigits(value: Int) = savedStateHandle.set("digits", value)
    private fun getDigits(): Int = savedStateHandle.get<Int>("digits") ?: 0
    private fun setPrecision(value: Int) = savedStateHandle.set("precision", value)
    private fun getPrecision(): Int = savedStateHandle.get<Int>("precision") ?: 0
    private fun setNegative(value: Boolean) = savedStateHandle.set("negative", value)
    private fun isNegative(): Boolean = savedStateHandle.get<Boolean>("negative") ?: false
    private fun setNewInput(value: Boolean) = savedStateHandle.set("new-input", value)
    private fun isNewInput(): Boolean = savedStateHandle.get<Boolean>("new-input") ?: true

    val canHaveDecimals = savedStateHandle.getStateFlow("precision", 0)
        .map { it > 0 }

    fun setup(
        amount: BigDecimal,
        precision: Int,
        isNegative: Boolean
    ) {
        setAmount(null)
        setPrecision(precision)
        setNegative(isNegative || amount < BigDecimal.ZERO)
        setCurrentNumber(amount)
        val fraction: Int
        if (amount.compareTo(BigDecimal.ZERO) != 0) {
            setDigits(amount.unscaledValue().toString().length)
            fraction = amount.scale()
        } else {
            setDigits(0)
            fraction = 0
        }
        setHasDecimalSeparator(fraction > 0)
        setDecimalPoints(fraction)
        setHistory("")
        setOperation("")
        setNewInput(true)
    }

    fun inputNumber(digit: String) {
        if (isNewInput()) {
            setCurrentNumber(BigDecimal.ZERO)
            setDigits(0)
            setDecimalPoints(0)
            setHasDecimalSeparator(false)
            setNewInput(false)
            if (getHistory().isNotEmpty()) {
                setNegative(false)
            }
        }
        var current = getCurrentNumber()
        val number = digit.toInt()
        val digits = getDigits()
        if (digits > 0) {
            current = BigDecimal(current.unscaledValue()).multiply(BigDecimal.TEN)
        }
        if (digits > 0 || number != 0)
            setDigits(digits + 1)
        if (number != 0) {
            current =
                if (isNegative())
                    current.subtract(BigDecimal.valueOf(number.toLong()))
                else
                    current.add(BigDecimal.valueOf(number.toLong()))
        }
        if (hasDecimalSeparator()) {
            val fraction = getDecimalPoints() + 1
            setDecimalPoints(fraction)
            current = BigDecimal.valueOf(current.toLong(), fraction)
        }
        setCurrentNumber(current)
    }

    fun getCurrentNumber(): BigDecimal =
        _currentNumber.value.convertToBigDecimal()


    fun separator() {
        if (hasDecimalSeparator())
            return

        setHasDecimalSeparator(true)
        if ( /*!StringUtils.isEmpty(mOperation) &&*/isNewInput()) {
            setNewInput(false)
            setCurrentNumber(BigDecimal.ZERO)
            if (getHistory().isNotEmpty()) {
                setNegative(false)
            }
        }
    }

    //"Backspace" operation
    fun back() {
        val hasOperation = getOperation().isNotBlank()
        val digits = getDigits()
        if ((isNewInput() && hasOperation) || digits == 0)
            return

        setNewInput(false)
        setDigits(digits - 1)
        var current = getCurrentNumber()
        if (hasDecimalSeparator()) {
            var fraction = getDecimalPoints()
            if (fraction > 0) {
                current = BigDecimal(
                    current.unscaledValue().divide(BigInteger.TEN),
                    --fraction
                )
                setDecimalPoints(fraction)
            } else {
                current = BigDecimal(current.unscaledValue().divide(BigInteger.TEN))
                setHasDecimalSeparator(false)
            }
        } else {
            current = BigDecimal(current.unscaledValue().divide(BigInteger.TEN))
        }
        setCurrentNumber(current)
    }

    //"Plus" operation
    fun plus() = operation("+")

    //"Minus" operation
    fun minus() = operation("-")

    //"Multiply" operation
    fun multiply() = operation("×")

    //"Divide" operation
    fun divide() = operation("÷")

    //"Equals" operation
    fun equals() {
        if (calculate()) {
            setCurrentNumber(getAmount() ?: BigDecimal.ZERO)
            setAmount(null)
            setDigits(getCurrentNumber().unscaledValue().toString().length)
            val fraction = getCurrentNumber().scale()
            setHasDecimalSeparator(fraction > 0)
            setDecimalPoints(fraction)
            setHistory("")
            setNewInput(true)
        }
    }

    //"Change sign" operation
    fun sign() {
        setNegative(!isNegative())
        setCurrentNumber(getCurrentNumber().negate())
    }

    //"Clear" operation
    fun reset() {
        setAmount(null)
        setCurrentNumber(BigDecimal.ZERO)
        setDigits(0)
        setDecimalPoints(0)
        setHasDecimalSeparator(false)
        setNewInput(true)
        setHistory("")
        setOperation("")
    }

    private fun operation(value: String) {
        if (getAmount() != null) {
            if (!isNewInput() && !calculate())
                return
        } else {
            setAmount(getCurrentNumber())
        }
        val changingOperation = getOperation().isNotBlank()
        if (changingOperation) {
            //Already pressed some operation. Just replacing it
            val history = getHistory()
            setHistory(history.removeRange(history.length - 3, history.length))
        } else {
            //There were no operations
            setHistory(getHistory() + getCurrentNumber().toString())
        }
        setCurrentNumber(getAmount() ?: BigDecimal.ZERO)
        setHistory(getHistory() + " $value ")
        setOperation(value)
        setNewInput(true)
    }

    private fun calculate(): Boolean {
        if (getOperation().isBlank())
            return false

        var amount = getAmount() ?: BigDecimal.ZERO
        when (getOperation()) {
            "+" -> amount = amount.add(getCurrentNumber())
            "-" -> amount = amount.subtract(getCurrentNumber())
            "×" -> amount = amount.multiply(getCurrentNumber())
            "÷" -> {
                if (getCurrentNumber().compareTo(BigDecimal.ZERO) == 0) {
                    return false
                }
                amount = amount.divide(getCurrentNumber(), MathContext.DECIMAL128)
                val precision = getPrecision()
                if (amount.scale() > precision) {
                    amount = amount.setScale(precision, RoundingMode.HALF_EVEN)
                }
            }
        }
        setAmount(amount)
        setOperation("")
        return true
    }
}
