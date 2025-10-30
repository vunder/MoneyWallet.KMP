package ru.alexeystarchikov.moneywallet.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.currentPlatform
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * @see [Testing documentation](http://d.android.com/tools/testing)
 */
class CurrencyUnitTest {
    @Test
    fun amountToText_Prefix_isCorrect() {
        val currency = Currency("", "$", 2, "USD", prefix = true, main = true)
        val amount = BigDecimal.fromDouble(450.24)
        val decimalChar = currentPlatform.decimalSeparator
        assertEquals(
            "$450${decimalChar}24",
            currency.amountToText(amount),
            "Default conversion"
        )
        assertEquals(
            "$450${decimalChar}24",
            currency.amountToText(amount, true),
            "With suffix"
        )
        assertEquals(
            "450${decimalChar}24",
            currency.amountToText(amount, false),
            "Without suffix"
        )
    }

    @Test
    fun amountToText_Suffix_isCorrect() {
        val currency = Currency("", "$", 2, "USD", prefix = false, main = true)
        val amount = BigDecimal.fromDouble(450.24)
        val decimalChar = currentPlatform.decimalSeparator
        assertEquals(
            "450${decimalChar}24$",
            currency.amountToText(amount),
            "Default conversion"
        )
        assertEquals(
            "450${decimalChar}24$",
            currency.amountToText(amount, true),
            "With suffix"
        )
        assertEquals(
            "450${decimalChar}24",
            currency.amountToText(amount, false),
            "Without suffix"
        )
    }

    @Test
    fun amountToText_Null_Amount() {
        val currency = Currency("", "", 2, "USD", prefix = false, main = true)
        val decimalChar = currentPlatform.decimalSeparator
        assertEquals(
            "0${decimalChar}00",
            currency.amountToText(null),
            "Default conversion"
        )
    }
}
