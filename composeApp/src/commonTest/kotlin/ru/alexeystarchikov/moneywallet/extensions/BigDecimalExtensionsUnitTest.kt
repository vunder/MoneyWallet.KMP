package ru.alexeystarchikov.moneywallet.extensions

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.Test
import kotlin.test.assertEquals

class BigDecimalExtensionsUnitTest {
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
