package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.ionspin.kotlin.bignum.integer.BigInteger
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.format
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.truncate

class AmountViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val decimalMode = DecimalMode(30, RoundingMode.ROUND_HALF_TO_EVEN)
    private val _currentNumber = savedStateHandle.getStateFlow("current-number", "")
    val currentNumber = combine(
        _currentNumber,
        savedStateHandle.getStateFlow("decimal-points", 0),
        savedStateHandle.getStateFlow("has-decimal-separator", false)
    ) { number, decimalPoints, hasDecimalSeparator ->
        val formattedNumber = number.convertToBigDecimal().toDouble().format(decimalPoints)
        if (hasDecimalSeparator && decimalPoints == 0)
            "$formattedNumber${getDecimalSeparator()}"
        else if (isNewInput() && decimalPoints > 0)
            formattedNumber.trimEnd('0')
        else
            formattedNumber
    }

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

    private fun setDecimalPoints(value: Int, isGreaterThenOne: Boolean) {
        savedStateHandle["decimal-points"] = value
        savedStateHandle["greater-then-one"] = isGreaterThenOne
    }

    private fun getDecimalPoints(): Int = savedStateHandle.get<Int>("decimal-points") ?: 0

    private fun getDecimalSeparator(): Char {
        val sample = 1.1.format(1)
        return sample.firstOrNull { !it.isDigit() } ?: '.'
    }

    // Is the current number > 1. Otherwise, it is between 0..1
    private fun isGreaterThenOne(): Boolean =
        savedStateHandle.get<Boolean>("greater-then-one") ?: false

    private fun setDigits(value: Int) = savedStateHandle.set("digits", value)
    private fun getDigits(): Int = savedStateHandle.get<Int>("digits") ?: 0
    private fun setPrecision(value: Int) = savedStateHandle.set("precision", value)
    private fun getPrecision(): Int = savedStateHandle.get<Int>("precision") ?: 0
    private fun setNegative(value: Boolean) = savedStateHandle.set("negative", value)
    private fun isNegative(): Boolean = savedStateHandle.get<Boolean>("negative") == true
    private fun setNewInput(value: Boolean) = savedStateHandle.set("new-input", value)
    private fun isNewInput(): Boolean = savedStateHandle.get<Boolean>("new-input") != false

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
        val fraction: Int

        if (amount.isZero()) {
            setDigits(0)
            fraction = 0
            setCurrentNumber(
                BigDecimal.fromInt(
                    0,
                    DecimalMode(30, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, 0)
                )
            )
        } else {
            val doubleAmount = amount.abs().toDouble()
            val truncatedAmount = truncate(doubleAmount)
            val difference = (doubleAmount - truncatedAmount).absoluteValue
            val amountSignFactor = if (amount.isNegative) -1 else 1
            if (difference > 10.0.pow(-precision.coerceAtLeast(2))) {
                // Has decimal part
//                val decimalPart = truncate(difference * 10.0.pow(precision)).toInt()
                val decimalPart = (difference * 10.0.pow(precision)).roundToInt()
                setCurrentNumber(
                    BigDecimal.fromDouble(
                        (truncatedAmount + decimalPart * 10.0.pow(-precision)) * amountSignFactor,
                        DecimalMode(30, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, precision.toLong())
                    )
                )
                fraction = decimalPart.toString().length
            } else {
                // No decimal part, integer value
                setCurrentNumber(
                    BigDecimal.fromInt(
                        truncatedAmount.toInt() * amountSignFactor,
                        DecimalMode(30, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, 0)
                    )
                )
                fraction = 0
            }
            setDigits(truncatedAmount.toInt().toString().length + fraction)
        }

        setHasDecimalSeparator(fraction > 0)
        setDecimalPoints(fraction, amount.abs() > BigDecimal.ONE)
        setHistory("")
        setOperation("")
        setNewInput(true)
    }

    fun inputNumber(digit: String) {
        if (isNewInput()) {
            setCurrentNumber(BigDecimal.zero())
            setDigits(0)
            setDecimalPoints(0, false)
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
            current = BigDecimal.fromBigInteger(current.significand).multiply(BigDecimal.TEN)
        }
        if (digits > 0 || number != 0)
            setDigits(digits + 1)
        if (number != 0) {
            current =
                if (isNegative())
                    current.subtract(BigDecimal.fromInt(number))
                else
                    current.add(BigDecimal.fromInt(number))
        }
        if (hasDecimalSeparator()) {
            val fraction = getDecimalPoints() + 1
            var exponent = digits - fraction.toLong()
            if (!isGreaterThenOne())
                exponent = -exponent.absoluteValue
            current = BigDecimal.fromBigIntegerWithExponent(
                current.significand,
                exponent
            ).scale(fraction.toLong())
            setDecimalPoints(fraction, current.abs() > BigDecimal.ONE)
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
            setCurrentNumber(BigDecimal.zero())
            if (getHistory().isNotEmpty()) {
                setNegative(false)
            }
        }
        setDecimalPoints(getDecimalPoints(), getCurrentNumber().abs() > BigDecimal.ONE)
    }

    //"Backspace" operation
    fun back() {
        val hasOperation = getOperation().isNotBlank()
        val digits = getDigits()
        if (isNewInput() && hasOperation)
            return

        if (digits == 0 && !hasDecimalSeparator())
            return

        setNewInput(false)
        var current = getCurrentNumber()
        if (hasDecimalSeparator()) {
            var fraction = getDecimalPoints()
            if (fraction > 0) {
                setDigits(digits - 1)
                var exponent = digits - 1 - (fraction--).toLong()
                if (!isGreaterThenOne())
                    exponent = -exponent.absoluteValue
                current = BigDecimal.fromBigIntegerWithExponent(
                    current.significand.divide(BigInteger.TEN),
                    exponent
                )
                setDecimalPoints(fraction, current.abs() > BigDecimal.ONE)
            } else {
                setHasDecimalSeparator(false)
                setDecimalPoints(0, current.abs() > BigDecimal.ONE)
                setCurrentNumber(current)
                return
            }
        } else {
            setDigits(digits - 1)
            current = BigDecimal.fromBigInteger(current.significand.divide(BigInteger.TEN))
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
            setCurrentNumber(getAmount() ?: BigDecimal.zero())
            setAmount(null)
            setDigits(getCurrentNumber().significand.toString().length)
            val fraction = max(getCurrentNumber().exponent, getCurrentNumber().scale).toInt()
            setHasDecimalSeparator(fraction > 0)
            setDecimalPoints(fraction, getCurrentNumber().abs() > BigDecimal.ONE)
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
        setCurrentNumber(BigDecimal.zero())
        setDigits(0)
        setDecimalPoints(0, false)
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
            val num = if (hasDecimalSeparator())
                getCurrentNumber().scale(getDecimalPoints().toLong())
            else
                getCurrentNumber()
//            setHistory(getHistory() + num.toDouble().format(getDecimalPoints()))
            setHistory(getHistory() + num.toPlainString())
        }
        setCurrentNumber(getAmount() ?: BigDecimal.zero())
        setHistory(getHistory() + " $value ")
        setOperation(value)
        setNewInput(true)
    }

    private fun calculate(): Boolean {
        if (getOperation().isBlank())
            return false

        var amount = getAmount() ?: BigDecimal.zero()
        val currentNumber = getCurrentNumber()
        when (getOperation()) {
            "+" -> amount = amount.add(currentNumber, decimalMode)
            "-" -> amount = amount.subtract(currentNumber, decimalMode)
            "×" -> {
                val amountDecimalPoints = if (amount.exponent == 0L)
                    amount.scale
                else
                    amount.precision
                val currentDecimalPoints = if (currentNumber.exponent == 0L)
                    currentNumber.scale
                else
                    currentNumber.precision
                amount = amount.multiply(currentNumber, decimalMode)
                if (amountDecimalPoints > 0 || currentDecimalPoints > 0)
                    amount = amount.scale(max(amountDecimalPoints, currentDecimalPoints))
            }
            "÷" -> {
                if (currentNumber.isZero()) {
                    return false
                }
                amount = amount.divide(currentNumber, decimalMode)
                val precision = getPrecision()
                val digits = amount.numberOfDecimalDigits()
                val pointIndex = amount.toStringExpanded().indexOf('.')
                val currentPrecision = if (pointIndex > 0)
                    digits - pointIndex + 1
                else
                    digits
                if (currentPrecision > precision) {
                    amount = amount.scale(precision.toLong())
                }
            }
        }
        setAmount(amount)
        setOperation("")
        return true
    }
}
