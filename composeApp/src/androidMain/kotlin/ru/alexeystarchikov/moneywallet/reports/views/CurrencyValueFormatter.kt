package ru.alexeystarchikov.moneywallet.reports.views

import com.github.mikephil.charting.formatter.ValueFormatter
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.Currency

class CurrencyValueFormatter(
    private val currency: Currency
) : ValueFormatter() {
    override fun getFormattedValue(value: Float): String {
        return currency.amountToText(BigDecimal.fromFloat(value))
    }
}
