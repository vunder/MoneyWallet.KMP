package ru.alexeystarchikov.moneywallet.Reports.presentation.DynamicsInCategories

import android.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.Reports.domain.CustomBarChartReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.DynamicsInCategoryChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.views.TitleValueMarkerView
import ru.alexeystarchikov.moneywallet.models.Currency

class ReportBarChartPresenter : CustomBarChartReportPresenter {
    @Composable
    override fun Render(
        modifier: Modifier,
        title: String,
        frequency: ReportFrequency,
        list: PersistentList<ChartItem>,
        reportCurrency: Currency
    ) {
        val textColor = MaterialTheme.colorScheme.onSurface.toArgb()

        AndroidView(
            modifier = modifier,
            factory = { context ->
                BarChart(context).apply {
                    axisRight.isEnabled = false
                    axisLeft.valueFormatter = LargeValueFormatter()
//        xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
//            val index = value.toInt()
//            if (::reportList.isInitialized && index >= 0 && index < reportList.size) reportList[index].Title else ""
//        }
                    xAxis.position = XAxis.XAxisPosition.BOTTOM
                    xAxis.setCenterAxisLabels(true)
                    xAxis.granularity = 1f
                    legend.isEnabled = true
                    description.isEnabled = false
                    animateX(500)
                    val mv = TitleValueMarkerView(context)
                    mv.chartView = this // For bounds control
                    marker = mv // Set the marker to the chart
                    axisLeft.textColor = textColor
                    xAxis.textColor = textColor
                }
            },
            update = { chart ->
                chart.clear()
                if (list.isNotEmpty() && list.first() is DynamicsInCategoryChartItem) {
                    chart.xAxis.valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            val index = value.toInt()
                            return if (index >= 0 && index < list.size)
                                list[index].Title
                            else ""
                        }
                    }
                    val barData = BarData()
                    val colors = intArrayOf(
                        Color.parseColor("#F44336"),
                        Color.parseColor("#3F51B5"),
                        Color.parseColor("#009688"),
                        Color.parseColor("#FFEB3B"),
                        Color.parseColor("#795548"),
                        Color.parseColor("#E91E63"),
                        Color.parseColor("#2196F3"),
                        Color.parseColor("#4CAF50"),
                        Color.parseColor("#FFC107"),
                        Color.parseColor("#9E9E9E"),
                        Color.parseColor("#9C27B0"),
                        Color.parseColor("#03A9F4"),
                        Color.parseColor("#8BC34A"),
                        Color.parseColor("#FF9800")
                    )
                    for (i in (list[0] as DynamicsInCategoryChartItem).months.indices) {
                        val entries = list.map { it as DynamicsInCategoryChartItem }.map {
                            BarEntry(
                                i.toFloat(),
                                it.months[i].Value.abs().toFloat() + 1,
                                it.months[i]
                            )
                        }
                        val dataSet = BarDataSet(
                            entries,
                            (list[0] as DynamicsInCategoryChartItem).months[i].Title
                        )
                        dataSet.color = colors[barData.dataSetCount % colors.size]
                        barData.addDataSet(dataSet)
                    }
                    val di = list[0] as DynamicsInCategoryChartItem
                    barData.barWidth = 0.8f / di.months.size
                    barData.setValueFormatter(object : LargeValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            return ""
                        }
//                        override fun getFormattedValue(
//                            value: Float,
//                            entry: Entry,
//                            dataSetIndex: Int,
//                            viewPortHandler: ViewPortHandler
//                        ): String {
////                        ChartItem ci = (ChartItem) entry.getData();
////                        return super.getFormattedValue(ci.Value.floatValue(), entry, dataSetIndex, viewPortHandler);
//                            // Empty string to hide values
//                            return ""
//                        }
                    })
                    chart.data = barData
                    if (barData.dataSets.size > 1) {
                        chart.groupBars(0f, 0.2f, 0f)
                    }
                    chart.xAxis.axisMinimum = 0f
                    chart.xAxis.axisMaximum = list.size.toFloat()
                    chart.invalidate() // refresh
                }
            }
        )
    }
}
