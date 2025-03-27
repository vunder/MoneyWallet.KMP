package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

@Composable
fun ReportBarChartView(
    modifier: Modifier = Modifier,
    title: String,
    list: ImmutableList<ChartItem>
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()

    AndroidView(
        modifier = modifier,
        factory = { context ->
            BarChart(context).apply {
                axisRight.isEnabled = false
                axisLeft.valueFormatter = LargeValueFormatter()
//        xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
//            if (barData.entryCount > 0) {
//                val index = value.toInt()
//                barData.getDataSetByIndex(0).getEntryForIndex(index).data as String
//            } else
//                ""
//        }
                xAxis.valueFormatter = BarDataValueFormatter(this)
                legend.isEnabled = false
                description.isEnabled = false
                animateX(500)
                axisLeft.textColor = textColor
                xAxis.textColor = textColor
            }
        },
        update = { barChart ->
            barChart.clear()
            if (list.isNotEmpty()) {
                val entries = list.mapIndexed { index, item ->
                    BarEntry(
                        index.toFloat(),
                        item.Value.toFloat(),
                        item.Title
                    )
                }
                val set = BarDataSet(entries, title)
                set.setColors(*ColorTemplate.COLORFUL_COLORS)
                val data = BarData(set)
                data.barWidth = 0.9f
                barChart.xAxis.labelCount = list.size
                barChart.data = data
                barChart.setFitBars(true)
                barChart.invalidate()
            }
        }
    )
}
