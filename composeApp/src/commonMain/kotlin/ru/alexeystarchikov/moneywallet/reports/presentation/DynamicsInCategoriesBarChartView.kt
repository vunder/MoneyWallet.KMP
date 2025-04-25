package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import io.github.koalaplot.core.ChartLayout
import io.github.koalaplot.core.Symbol
import io.github.koalaplot.core.bar.DefaultVerticalBar
import io.github.koalaplot.core.bar.GroupedVerticalBarPlot
import io.github.koalaplot.core.legend.FlowLegend
import io.github.koalaplot.core.legend.LegendLocation
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import nl.jacobras.humanreadable.HumanReadable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem

@OptIn(ExperimentalKoalaPlotApi::class)
@Composable
fun DynamicsInCategoriesBarChartView(
    modifier: Modifier,
    list: ImmutableList<ChartItem>
) {
    if (list.isEmpty())
        return

    val data = list.map { it as DynamicsInCategoryChartItem }
    val max = data
        .flatMap { it.months }
        .maxOf { it.Value.abs() }
        .toFloat()

//    val colors = generateHueColorPalette(data.firstOrNull()?.months?.size?.coerceAtLeast(1) ?: 1)
    val colors = listOf(
        Color(0xFFF44336),
        Color(0xFF3F51B5),
        Color(0xFF009688),
        Color(0xFFFFEB3B),
        Color(0xFF795548),
        Color(0xFFE91E63),
        Color(0xFF2196F3),
        Color(0xFF4CAF50),
        Color(0xFFFFC107),
        Color(0xFF9E9E9E),
        Color(0xFF9C27B0),
        Color(0xFF03A9F4),
        Color(0xFF8BC34A),
        Color(0xFFFF9800)
    )

    ChartLayout(
        modifier = modifier,
        legend = {
            FlowLegend(
                itemCount = data[0].months.size,
                symbol = { Symbol(shape = RectangleShape, fillBrush = SolidColor(colors[it])) },
                label = { Text(data[0].months[it].Title) }
            )
        },
        legendLocation = LegendLocation.BOTTOM
    ) {
        XYGraph(
            modifier = Modifier.fillMaxSize(),
            xAxisModel = remember { CategoryAxisModel(data.map { it.Title }) },
            yAxisModel = rememberFloatLinearAxisModel(0f..max, minorTickCount = 0),
            yAxisLabels = { HumanReadable.abbreviation(it) }
        ) {
            GroupedVerticalBarPlot {
                data[0].months.indices.forEach { index ->
                    series {
                        data.forEach {
                            item(it.Title, 0f, it.months[index].Value.abs().toFloat()) {
                                DefaultVerticalBar(
                                    brush = SolidColor(colors[index]),
                                    shape = RectangleShape,
                                    hoverElement = {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = it.months[index].Title,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Text(
                                                text = it.months[index].ValueText,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

//    AndroidView(
//        modifier = modifier,
//        factory = { context ->
//            BarChart(context).apply {
//                axisRight.isEnabled = false
//                axisLeft.valueFormatter = LargeValueFormatter()
////        xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
////            val index = value.toInt()
////            if (::reportList.isInitialized && index >= 0 && index < reportList.size) reportList[index].Title else ""
////        }
//                xAxis.position = XAxis.XAxisPosition.BOTTOM
//                xAxis.setCenterAxisLabels(true)
//                xAxis.granularity = 1f
//                legend.isEnabled = true
//                description.isEnabled = false
//                animateX(500)
//                val mv = TitleValueMarkerView(context)
//                mv.chartView = this // For bounds control
//                marker = mv // Set the marker to the chart
//                axisLeft.textColor = textColor
//                xAxis.textColor = textColor
//            }
//        },
//        update = { chart ->
//            chart.clear()
//            if (list.isNotEmpty() && list.first() is DynamicsInCategoryChartItem) {
//                chart.xAxis.valueFormatter = object : ValueFormatter() {
//                    override fun getFormattedValue(value: Float): String {
//                        val index = value.toInt()
//                        return if (index >= 0 && index < list.size)
//                            list[index].Title
//                        else ""
//                    }
//                }
//                val barData = BarData()
//                val colors = intArrayOf(
//                    Color.parseColor(0xF44336"),
//                    Color.parseColor(0x3F51B5"),
//                    Color.parseColor(0x009688"),
//                    Color.parseColor(0xFFEB3B"),
//                    Color.parseColor(0x795548"),
//                    Color.parseColor(0xE91E63"),
//                    Color.parseColor(0x2196F3"),
//                    Color.parseColor(0x4CAF50"),
//                    Color.parseColor(0xFFC107"),
//                    Color.parseColor(0x9E9E9E"),
//                    Color.parseColor(0x9C27B0"),
//                    Color.parseColor(0x03A9F4"),
//                    Color.parseColor(0x8BC34A"),
//                    Color.parseColor(0xFF9800")
//                )
//                for (i in (list[0] as DynamicsInCategoryChartItem).months.indices) {
//                    val entries = list.map { it as DynamicsInCategoryChartItem }.map {
//                        BarEntry(
//                            i.toFloat(),
//                            it.months[i].Value.abs().toFloat() + 1,
//                            it.months[i]
//                        )
//                    }
//                    val dataSet = BarDataSet(
//                        entries,
//                        (list[0] as DynamicsInCategoryChartItem).months[i].Title
//                    )
//                    dataSet.color = colors[barData.dataSetCount % colors.size]
//                    barData.addDataSet(dataSet)
//                }
//                val di = list[0] as DynamicsInCategoryChartItem
//                barData.barWidth = 0.8f / di.months.size
//                barData.setValueFormatter(object : LargeValueFormatter() {
//                    override fun getFormattedValue(value: Float): String {
//                        return ""
//                    }
////                        override fun getFormattedValue(
////                            value: Float,
////                            entry: Entry,
////                            dataSetIndex: Int,
////                            viewPortHandler: ViewPortHandler
////                        ): String {
//////                        ChartItem ci = (ChartItem) entry.getData();
//////                        return super.getFormattedValue(ci.Value.floatValue(), entry, dataSetIndex, viewPortHandler);
////                            // Empty string to hide values
////                            return ""
////                        }
//                })
//                chart.data = barData
//                if (barData.dataSets.size > 1) {
//                    chart.groupBars(0f, 0.2f, 0f)
//                }
//                chart.xAxis.axisMinimum = 0f
//                chart.xAxis.axisMaximum = list.size.toFloat()
//                chart.invalidate() // refresh
//            }
//        }
//    )
}