package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import android.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidViewBinding
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.databinding.FragmentLoanCalculatorChartBinding
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData

@Composable
fun ChartContent(
    entries: PersistentList<LoanData>,
    modifier: Modifier = Modifier
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()

    AndroidViewBinding(
        modifier = modifier,
        factory = { inflater, group, parent ->
            FragmentLoanCalculatorChartBinding.inflate(inflater, group, parent).apply {
                chart.legend.isEnabled = false
                chart.description.isEnabled = false
                chart.xAxis.textColor = textColor
                chart.axisLeft.textColor = textColor
                chart.axisRight.textColor = textColor
            }
        },
        update = {
            val entries1: MutableList<BarEntry> = ArrayList()
            val entries2: MutableList<BarEntry> = ArrayList()
            for (item in entries) {
                entries1.add(BarEntry(item.period.toFloat(), item.amountLeft.toFloat()))
                entries2.add(BarEntry(item.period.toFloat(), item.amount.toFloat()))
            }
            val groupSpace = 0.06f
            val barSpace = 0.02f // x2 dataset
            val barWidth = 0.45f // x2 dataset
            // (0.02 + 0.45) * 2 + 0.06 = 1.00 -> interval per "group"
            val barDataSet1 = BarDataSet(entries1, "Amount left")
            barDataSet1.color = Color.rgb(107, 212, 224)
            val barDataSet2 = BarDataSet(entries2, "Total payments")
            barDataSet2.color = Color.rgb(18, 143, 181)
            val barData = BarData(barDataSet1, barDataSet2)
            barData.barWidth = barWidth // set the width of each bar
            barData.setValueTextColor(textColor)
            chart.data = barData
            if (entries.isNotEmpty()) {
                if (barData.dataSets.size > 1)
                    chart.groupBars(
                        entries[0].period.toFloat(),
                        groupSpace,
                        barSpace
                    ) // perform the "explicit" grouping
                chart.xAxis.axisMinimum = entries[0].period.toFloat()
                chart.xAxis.axisMaximum = entries[entries.size - 1].period + 1.toFloat()
                chart.animateXY(300, 300)
            }
            chart.invalidate()
        }
    )
}
