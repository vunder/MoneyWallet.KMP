package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import io.github.koalaplot.core.bar.DefaultBar
import io.github.koalaplot.core.bar.VerticalBarPlot
import io.github.koalaplot.core.gestures.GestureConfig
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.AxisContent
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberAxisStyle
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

@OptIn(ExperimentalKoalaPlotApi::class)
@Composable
fun ReportBarChartView(
    modifier: Modifier = Modifier,
    list: ImmutableList<ChartItem>
) {
    if (list.isEmpty())
        return

    val min = list
        .minOf { it.Value }
        .toFloat()
    val max = list
        .maxOf { it.Value }
        .toFloat()
    val colors = COLORFUL_COLORS

    XYGraph(
        modifier = modifier,
        xAxisModel = remember(list) { CategoryAxisModel(list.map { it.Title }) },
        yAxisModel = rememberFloatLinearAxisModel(
            if (min == max)
                min..(min + 1)
            else
                min..max,
            minorTickCount = 0
        ),
        xAxisContent = AxisContent(
            labels = {},
            title = {},
            style = rememberAxisStyle()
        ),
        yAxisContent = AxisContent(
            labels = {},
            title = {},
            style = rememberAxisStyle()
        ),
        gestureConfig = GestureConfig(
            panXEnabled = true,
            panYEnabled = true,
            zoomXEnabled = true,
            zoomYEnabled = true,
            independentZoomEnabled = true
        )
    ) {
        VerticalBarPlot(
            xData = list.map { it.Title },
            yData = list.map { it.Value.toFloat() },
            bar = { _, index, _ ->
                DefaultBar(SolidColor(colors[index % colors.size]))
            }
        )
    }

//    AndroidView(
//        modifier = modifier,
//        factory = { context ->
//            BarChart(context).apply {
//                axisRight.isEnabled = false
//                axisLeft.valueFormatter = LargeValueFormatter()
////        xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
////            if (barData.entryCount > 0) {
////                val index = value.toInt()
////                barData.getDataSetByIndex(0).getEntryForIndex(index).data as String
////            } else
////                ""
////        }
//                xAxis.valueFormatter = BarDataValueFormatter(this)
//                legend.isEnabled = false
//                description.isEnabled = false
//                animateX(500)
//                axisLeft.textColor = textColor
//                xAxis.textColor = textColor
//            }
//        },
//        update = { barChart ->
//            barChart.clear()
//            if (list.isNotEmpty()) {
//                val entries = list.mapIndexed { index, item ->
//                    BarEntry(
//                        index.toFloat(),
//                        item.Value.toFloat(),
//                        item.Title
//                    )
//                }
//                val set = BarDataSet(entries, title)
//                set.setColors(*ColorTemplate.COLORFUL_COLORS)
//                val data = BarData(set)
//                data.barWidth = 0.9f
//                barChart.xAxis.labelCount = list.size
//                barChart.data = data
//                barChart.setFitBars(true)
//                barChart.invalidate()
//            }
//        }
//    )
}
