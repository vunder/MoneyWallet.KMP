package ru.alexeystarchikov.moneywallet.models

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.extensions.formatWith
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
            amount.formatWith(currentPlatform, currency, true),
            "Default conversion"
        )
    }

    @Test
    fun amountToText_Suffix_isCorrect() {
        val currency = Currency("", "$", 2, "USD", prefix = false, main = true)
        val amount = BigDecimal.fromDouble(450.24)
        val decimalChar = currentPlatform.decimalSeparator
        assertEquals(
            "450${decimalChar}24$",
            amount.formatWith(currentPlatform, currency, true),
            "Default conversion"
        )
    }

    @Test
    fun amountToText_Null_Amount() {
        val currency = Currency("", "", 2, "USD", prefix = false, main = true)
        val decimalChar = currentPlatform.decimalSeparator
        assertEquals(
            "0${decimalChar}00",
            null.formatWith(currentPlatform, currency, true),
            "Default conversion"
        )
    }
}
