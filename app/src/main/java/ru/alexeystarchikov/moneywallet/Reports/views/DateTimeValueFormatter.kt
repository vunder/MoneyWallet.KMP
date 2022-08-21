package ru.alexeystarchikov.moneywallet.Reports.views

import com.github.mikephil.charting.formatter.ValueFormatter
import java.text.DateFormat

class DateTimeValueFormatter(
    private val dateFormat: DateFormat?
) : ValueFormatter() {
    override fun getFormattedValue(value: Float): String =
        dateFormat?.format(value) ?: ""
}
