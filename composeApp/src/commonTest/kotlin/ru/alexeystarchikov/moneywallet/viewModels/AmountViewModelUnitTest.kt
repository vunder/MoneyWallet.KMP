package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.toInt
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AmountViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var sut: AmountViewModel

    @BeforeTest
    fun setup() {
        savedStateHandleMock = SavedStateHandle()

        sut = AmountViewModel(savedStateHandleMock)
    }

    @Test
    fun setup_withFractionalAmount_doesNotThrow() {
        // amounts from DB/conversion may carry a DecimalMode with RoundingMode.NONE
        sut.setup(
            BigDecimal.parseStringWithMode("12.34", DecimalMode(20, RoundingMode.NONE)),
            2,
            false
        )
        assertEquals(12.34, sut.getCurrentNumber().toDouble())
    }

    @Test
    fun shouldReturn524() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("5")
        sut.inputNumber("2")
        sut.inputNumber("4")
        assertEquals(524.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun shouldReturn524Too() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("5")
        sut.inputNumber("2")
        sut.inputNumber("4")
        sut.separator()
        assertEquals(524.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun shouldReturn524_1() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("5")
        sut.inputNumber("2")
        sut.inputNumber("4")
        sut.separator()
        sut.inputNumber("1")
        assertEquals(524.1, sut.getCurrentNumber().toDouble(), 0.01)
    }

    @Test
    fun shouldReturn123_456() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")
        sut.separator()
        sut.inputNumber("4")
        sut.inputNumber("5")
        sut.inputNumber("6")
        assertEquals(123.456, sut.getCurrentNumber().toDouble(), 1e-4)
    }

    @Test
    fun shouldReturn583839_5831() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("5")
        sut.inputNumber("8")
        sut.inputNumber("3")
        sut.inputNumber("8")
        sut.inputNumber("3")
        sut.inputNumber("9")
        sut.separator()
        sut.inputNumber("5")
        sut.inputNumber("8")
        sut.inputNumber("3")
        sut.inputNumber("1")
        assertEquals(583839.5831, sut.getCurrentNumber().toDouble(), 1e-5)
    }

    @Test
    fun shouldReturn123_456_del_del_del() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")
        sut.separator()
        sut.inputNumber("4")
        sut.inputNumber("5")
        sut.inputNumber("6")
        sut.back()
        sut.back()
        sut.back()
        assertEquals(123.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun shouldReturn123_456_del_del_del_1() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")
        sut.separator()
        sut.inputNumber("4")
        sut.inputNumber("5")
        sut.inputNumber("6")
        sut.back()
        sut.back()
        sut.back()
        sut.inputNumber("1")
        assertEquals(123.1, sut.getCurrentNumber().toDouble(), 1e-2)
    }

    @Test
    fun shouldReturn123_456_del_del_del_del() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")
        sut.separator()
        sut.inputNumber("4")
        sut.inputNumber("5")
        sut.inputNumber("6")
        sut.back()
        sut.back()
        sut.back()
        sut.back()
        assertEquals(123.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun shouldReturn123_456_del_del_del_del_1() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")
        sut.separator()
        sut.inputNumber("4")
        sut.inputNumber("5")
        sut.inputNumber("6")
        sut.back()
        sut.back()
        sut.back()
        sut.back()
        sut.inputNumber("1")
        assertEquals(1231.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun number_after_operation() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.inputNumber("1")
        sut.plus()
        sut.inputNumber("4")
        sut.inputNumber("2")
        sut.separator()
        sut.inputNumber("1")
        assertEquals("101 + ", sut.history.value)
        assertEquals(42.1, sut.getCurrentNumber().toDouble(), 1e-2)
    }

    @Test
    fun plus_operation() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.inputNumber("1")
        sut.plus()
        sut.inputNumber("4")
        sut.inputNumber("2")
        sut.separator()
        sut.inputNumber("1")
        sut.equals()
        assertEquals(143.1, sut.getCurrentNumber().toDouble(), 1e-2)
        assertEquals("", sut.history.value)
    }

    @Test
    fun plus_minus_operations() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.plus()
        sut.inputNumber("2")
        sut.plus()
        sut.inputNumber("3")
        sut.minus()
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.plus()
        sut.inputNumber("1")
        sut.inputNumber("5")
        sut.separator()
        sut.inputNumber("1")
        sut.equals()
        assertEquals(11.1, sut.getCurrentNumber().toDouble(), 1e-2)
    }

    @Test
    fun inputingNegative() {
        sut.setup(BigDecimal.TEN, 2, true)
        sut.inputNumber("3")
        sut.multiply()
        sut.inputNumber("2")
        assertEquals("-3 × ", sut.history.value)
        sut.equals()
        assertEquals(-6.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun startsFromTen() {
        sut.setup(BigDecimal.TEN, 2, false)
        sut.minus()
        sut.inputNumber("3")
        sut.multiply()
        sut.inputNumber("2")
        assertEquals("10 - 3 × ", sut.history.value)
        sut.equals()
        assertEquals(14.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun changingSign() {
        sut.setup(BigDecimal.TEN, 2, false)
        sut.plus()
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.sign()
        sut.inputNumber("4")
        sut.equals()
        assertEquals(-94.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun deviceByZeroInEquals() {
        sut.setup(BigDecimal.TEN, 2, false)
        sut.divide()
        sut.inputNumber("0")
        sut.equals()
        assertEquals(0.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun clearOperation() {
        sut.setup(BigDecimal.TEN, 2, false)
        sut.plus()
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.sign()
        sut.inputNumber("4")
        sut.reset()
        assertEquals(0.0, sut.getCurrentNumber().toDouble(), 0.0)
        assertEquals("", sut.history.value)
    }

    @Test
    fun longFraction() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("4")
        sut.inputNumber("7")
        sut.separator()
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")
        sut.inputNumber("4")
        sut.inputNumber("5")
        sut.plus()
        assertEquals("47.12345 + ", sut.history.value)
        sut.inputNumber("1")
        sut.equals()
        assertEquals(48.12345, sut.getCurrentNumber().toDouble(), 1e-6)
    }

    @Test
    fun backAfterSetup() {
        sut.setup(BigDecimal.fromDouble(144.55), 2, false)
        sut.back()
        sut.back()
        sut.separator()
        sut.inputNumber("3")
        assertEquals(144.3, sut.getCurrentNumber().toDouble(), 1e-2)
    }

    @Test
    fun operationsAfterEquals() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.minus()
        sut.inputNumber("3")
        sut.equals()
        sut.plus()
        assertEquals("7 + ", sut.history.value)
        sut.inputNumber("3")
        sut.equals()
        assertEquals(10.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun crashOnMinusAfterReset() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.minus()
        sut.inputNumber("3")
        sut.plus()
        sut.reset()
        sut.inputNumber("2")
        sut.inputNumber("6")
        sut.separator()
        sut.inputNumber("0")
        sut.minus()
        assertEquals("26.0 - ", sut.history.value)
        assertEquals(26.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun crashOnClear() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("7")
        sut.inputNumber("6")
        sut.inputNumber("9")
        sut.minus()
        sut.sign()
        sut.inputNumber("6")
        sut.separator()
        sut.divide()
        sut.inputNumber("1")
        sut.inputNumber("9")
        sut.inputNumber("0")
        sut.inputNumber("5")
        sut.inputNumber("8")
        sut.inputNumber("3")
        sut.multiply()
        sut.reset()
        sut.reset()
        sut.equals()
        assertEquals("", sut.history.value)
        assertEquals(0.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun deleteAfterSomeCalculations() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("5")
        sut.inputNumber("2")
        sut.divide()
        sut.inputNumber("2")
        sut.plus()
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")
        sut.inputNumber("4")
        sut.back()
        sut.back()
        sut.separator()
        sut.inputNumber("9")
        sut.inputNumber("8")
        assertEquals(12.98, sut.getCurrentNumber().toDouble(), 1e-3)
    }

    @Test
    fun fullNumberDeleteInCalculation() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.inputNumber("0")
        sut.plus()
        sut.inputNumber("5")
        sut.inputNumber("0")
        sut.back()
        sut.back()
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.equals()
        assertEquals(112.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun fullNumberDeleteInCalculation1() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.inputNumber("0")
        sut.plus()
        sut.inputNumber("5")
        sut.inputNumber("1")
        sut.back()
        sut.back()
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.equals()
        assertEquals(112.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun shouldResetAfterEqual() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.separator()
        sut.inputNumber("5")
        sut.divide()
        sut.inputNumber("2")
        sut.equals()
        sut.inputNumber("1")
        assertEquals(1.0, sut.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun shouldRoundAfterDevice() {
        sut.setup(BigDecimal.ZERO, 1, false)
        sut.inputNumber("8")
        sut.separator()
        sut.inputNumber("5")
        sut.divide()
        sut.inputNumber("4")
        sut.equals() //2.125
        assertEquals(2.1, sut.getCurrentNumber().toDouble(), 1e-2)
    }

    @Test
    fun shouldCalculateAfterMultipleOnPoint() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.multiply()
        sut.separator()
        sut.inputNumber("5")
        sut.equals()
        assertEquals(5.0, sut.getCurrentNumber().toDouble(), 1e-2)
    }

    @Test
    fun `should delete digits from long decimal`() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("0")
        sut.separator()
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("0")
        sut.inputNumber("0")
        sut.inputNumber("3")
        sut.back()
        sut.back()
        sut.back()

        assertEquals(0.12, sut.getCurrentNumber().toDouble(), 1e-4)
    }

    @Test
    fun shouldGetFloatAfterSeparator() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.separator()
        sut.inputNumber("1")
        sut.inputNumber("7")
        assertEquals(0.17, sut.getCurrentNumber().toDouble(), 1e-2)
    }

    @Test
    fun `separator should be visible after integer input`() = runTest {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.inputNumber("0")

        sut.separator()

        val currentValue = sut.currentNumber.first()
        assertTrue(
            currentValue == "100." || currentValue == "100,",
            "Unexpected value: $currentValue"
        )
    }

    @Test
    fun `backspace should remove only trailing separator`() = runTest {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("0")
        sut.inputNumber("0")
        sut.separator()

        sut.back()

        assertEquals(BigDecimal.fromInt(100), sut.getCurrentNumber())
        assertEquals("100", sut.currentNumber.first())
    }

    @Test
    fun `setup integer should not show separator until typed`() = runTest {
        sut.setup(BigDecimal.fromInt(100), 2, false)

        val setupValue = sut.currentNumber.first()
        assertEquals(100.0, sut.getCurrentNumber().toDouble(), 0.0)
        assertTrue(!setupValue.endsWith('.') && !setupValue.endsWith(','), "Unexpected value: $setupValue")
    }

    @Test
    fun `backspace should clear separator when value is zero`() = runTest {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.separator()

        sut.back()

        assertEquals("0", sut.currentNumber.first())
        assertEquals(false, savedStateHandleMock["has-decimal-separator"])
    }

    @Test
    fun shouldReplaceOperation() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.inputNumber("7")
        sut.minus()
        sut.inputNumber("5")
        sut.divide()
        sut.plus()
        sut.multiply()
        sut.plus()
        sut.inputNumber("3")
        sut.equals()
        assertEquals(15, sut.getCurrentNumber().toInt())
    }

    @Test
    fun shouldPassDivisionByZeroWithoutInputingNumber() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.multiply()
        sut.divide()
        sut.equals()
    }

    @Test
    fun shouldPassDivisionByZero() {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("0")
        sut.separator()
        sut.inputNumber("0")
        sut.inputNumber("0")
        sut.inputNumber("0")
        sut.multiply()
        sut.divide()
        sut.equals()
    }

    @Test
    fun `should limit decimals with precision value`() {
        sut.setup(BigDecimal.fromInt(5), 1, false)
        sut.divide()
        sut.inputNumber("4")
        sut.equals()

        assertEquals(BigDecimal.fromInt(13).divide(BigDecimal.TEN), sut.getCurrentNumber())
    }

    @Test
    fun `should input decimal number between 0-1 when starting with separator`() = runTest {
        sut.setup(BigDecimal.fromInt(0), 2, false)

        sut.separator()
        sut.inputNumber("1")
        sut.inputNumber("2")
        sut.inputNumber("3")

        assertEquals(0.123.format(3), sut.currentNumber.first())
    }

    @Test
    fun `should input decimal number between 0-1 when starting with zero`() = runTest {
        sut.setup(BigDecimal.fromInt(0), 2, false)

        sut.inputNumber("0")
        sut.separator()
        sut.inputNumber("3")
        sut.inputNumber("2")
        sut.inputNumber("1")

        assertEquals(0.321.format(3), sut.currentNumber.first())
    }

    @Test
    fun `setup should have zero digits and zero fraction and not decimal separator when input amount is zero`() {
        sut.setup(BigDecimal.ZERO, 10, true)

        assertEquals(0, savedStateHandleMock["digits"])
        assertEquals(0, savedStateHandleMock["decimal-points"])
        assertEquals(false, savedStateHandleMock["has-decimal-separator"])
    }

    @Test
    fun `setup should have zero fraction when input value has no fractional part`() {
        sut.setup(BigDecimal.fromDouble(500.0), 2, false)

        assertEquals(0, savedStateHandleMock["decimal-points"])
    }

    @Test
    fun `setup should have zero fraction when input value has fractional less than precision`() {
        sut.setup(BigDecimal.fromDouble(500.009), 2, false)

        assertEquals(0, savedStateHandleMock["decimal-points"])
    }

    @Test
    fun `setup should define digits when input value has no fractional part`() {
        sut.setup(BigDecimal.fromDouble(500.0), 2, false)

        assertEquals(3, savedStateHandleMock["digits"])
    }

    @Test
    fun `setup should define digits when input value has fractional less than precision`() {
        sut.setup(BigDecimal.fromDouble(500.009), 2, false)

        assertEquals(3, savedStateHandleMock["digits"])
    }

    @Test
    fun `setup should get digits and fraction from input`() {
        sut.setup(BigDecimal.fromDouble(123.45), 2, false)

        assertEquals(5, savedStateHandleMock["digits"])
        assertEquals(2, savedStateHandleMock["decimal-points"])
    }

    @Test
    fun `setup should get digits and fraction from input and truncate input with precision`() {
        sut.setup(BigDecimal.fromDouble(123.4511112), 2, false)

        assertEquals(5, savedStateHandleMock["digits"])
        assertEquals(2, savedStateHandleMock["decimal-points"])
    }

    @Test
    fun `setup should set current number with scale of input precision`() {
        sut.setup(BigDecimal.fromDouble(123.4511112), 3, false)

        assertEquals(3, sut.getCurrentNumber().scale)
    }

    @Test
    fun `setup should set current number with zero scale when input amount has not fractional part`() {
        sut.setup(BigDecimal.fromDouble(123.0), 3, false)

        assertEquals(0, sut.getCurrentNumber().scale)
    }

    @Test
    fun `setup should set current number with zero scale when input amount has fractional less that precision`() {
        sut.setup(BigDecimal.fromDouble(123.0009999), 3, false)

        assertEquals(0, sut.getCurrentNumber().scale)
    }

    @Test
    fun `setup keep origin negative sign`() {
        listOf(false, true).forEach { value ->
            sut.setup(BigDecimal.fromInt(-15), 2, value)

            assertEquals(BigDecimal.fromInt(-15), sut.getCurrentNumber())
        }
    }

    @Test
    fun `setup should set current number as negative when negative input has fractional part`() {
        sut.setup(BigDecimal.fromDouble(-15.43), 2, true)

        assertTrue(sut.getCurrentNumber() < 0, "${sut.getCurrentNumber()} is not negative")
    }

    @Test
    fun `setup should set current number as positive when positive input has fractional part`() {
        sut.setup(BigDecimal.fromDouble(15.43), 2, false)

        assertTrue(sut.getCurrentNumber() > 0, "${sut.getCurrentNumber()} is not positive")
    }

    @Test
    fun `setup should set current number as positive when positive input without fractional part`() {
        sut.setup(BigDecimal.fromInt(15), 2, false)

        assertTrue(sut.getCurrentNumber() > 0, "${sut.getCurrentNumber()} is not positive")
    }

    @Test
    fun `setup should handle correct numbers that in Double cannot hold entire decimal part`() =
        runTest {
            sut.setup(BigDecimal.parseString("-29.9"), 2, true)

            assertEquals((-29.9).format(1), sut.currentNumber.first())
        }

    @Test
    fun `setup should handle correct numbers that in Double cannot hold entire decimal part from json`() =
        runTest {
            val json =
                "{\"significand\":{\"magnitude\":[299],\"sign\":\"NEGATIVE\"},\"exponent\":1,\"decimalMode\":{\"decimalPrecision\":3,\"roundingMode\":\"ROUND_HALF_AWAY_FROM_ZERO\",\"scale\":1}}"
            val amount = Json.decodeFromString(BigDecimalArraySerializer, json)
            sut.setup(amount, 2, true)

            assertEquals((-29.9).format(1), sut.currentNumber.first())
        }

    @Test
    fun `should process initial precision`() = runTest {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.separator()
        sut.inputNumber("0")
        sut.inputNumber("5")
        sut.multiply()
        sut.inputNumber("2")
        sut.inputNumber("5")
        sut.equals()
        assertEquals(26.25.format(2), sut.currentNumber.first())
    }

    @Test
    fun `should show trailing zeros`() = runTest {
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("1")
        sut.separator()
        sut.inputNumber("0")
        assertEquals("1.0", sut.currentNumber.first())
    }

    @Test
    fun `setup keeps amounts above Int range`() {
        sut.setup(BigDecimal.parseString("3000000000"), 0, false)
        assertEquals(0, BigDecimal.parseString("3000000000").compareTo(sut.getCurrentNumber()))
    }

    @Test
    fun `setup keeps leading zero in decimal part`() = runTest {
        sut.setup(BigDecimal.parseString("1.05"), 2, false)
        assertEquals(0, BigDecimal.parseString("1.05").compareTo(sut.getCurrentNumber()))
        sut.back()
        assertEquals("1.0", sut.currentNumber.first())
    }

    @Test
    fun `calculated result can be summed with database amounts`() {
        // DB amounts carry DECIMAL_MODE; a calculator result with another rounding mode made bignum throw
        sut.setup(BigDecimal.ZERO, 2, false)
        sut.inputNumber("5")
        sut.plus()
        sut.inputNumber("3")
        sut.equals()
        val fromDb = BigDecimalTypeConverter.toNullableBigDecimal(1.5)!!
        assertEquals(9.5, fromDb.add(sut.getCurrentNumber()).toDouble())
    }
}
