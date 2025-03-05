package ru.alexeystarchikov.moneywallet.reports.presentation

import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.formatter.ValueFormatter

class BarDataValueFormatter(
    private val chart: BarChart
) : ValueFormatter() {
    override fun getFormattedValue(value: Float): String =
        if (chart.barData.entryCount > 0) {
            val index = value.toInt()
            val dataset = chart.barData.getDataSetByIndex(0)
            if (index < dataset.entryCount - 1)
                dataset.getEntryForIndex(index).data as String
            else
                ""
        } else
            ""
}
