package ru.alexeystarchikov.moneywallet.Reports.views

import com.github.mikephil.charting.formatter.ValueFormatter
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

class CurrencyValueFormatter(
    private val currency: Currency
) : ValueFormatter() {
    override fun getFormattedValue(value: Float): String {
        return currency.amountToText(BigDecimal.valueOf(value.toDouble()))
    }
}
