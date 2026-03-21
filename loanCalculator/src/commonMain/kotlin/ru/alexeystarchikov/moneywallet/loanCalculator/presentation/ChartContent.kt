package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.tooling.preview.Preview
import io.github.koalaplot.core.bar.DefaultBar
import io.github.koalaplot.core.bar.VerticalBarPlot
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.AxisContent
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberAxisStyle
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalKoalaPlotApi::class)
@Composable
fun ChartContent(
    entries: ImmutableList<LoanData>,
    modifier: Modifier = Modifier
) {
    val periods = entries.data.map { it.period }
    val min = minOf(
        entries.data.minOfOrNull { it.amount } ?: 0.0,
        entries.data.minOfOrNull { it.amountLeft } ?: 0.0
    ).toFloat()
    val max = maxOf(
        entries.data.maxOfOrNull { it.amount } ?: 0.0,
        entries.data.maxOfOrNull { it.amountLeft } ?: 0.0
    ).toFloat()

    XYGraph(
        modifier = modifier,
        xAxisModel = remember(entries.size) { CategoryAxisModel(periods) },
        yAxisModel = rememberFloatLinearAxisModel(
            if (min == max)
                min..(min + 1)
            else
                min..max
        ),
        xAxisContent = AxisContent(
            labels = {},
            title = {},
            style = rememberAxisStyle()
        ),
        yAxisContent = AxisContent(
            labels = { currentPlatform.formatNumber(it) },
            title = {},
            style = rememberAxisStyle()
        )
    ) {
        VerticalBarPlot(
            xData = periods,
            yData = entries.data.map { it.amountLeft.toFloat() },
            bar = { _, _, _ ->
                DefaultBar(SolidColor(Color(107, 212, 224)))
            }
        )
        VerticalBarPlot(
            xData = periods,
            yData = entries.data.map { it.amount.toFloat() },
            bar = { _, _, _ ->
                DefaultBar(SolidColor(Color(18, 143, 181)))
            }
        )
    }

//    AndroidView(
//        modifier = modifier,
//        factory = { context ->
//            com.github.mikephil.charting.charts.BarChart(context).apply {
//                legend.isEnabled = false
//                description.isEnabled = false
//                xAxis.textColor = textColor
//                axisLeft.textColor = textColor
//                axisRight.textColor = textColor
//            }
//        },
//        update = { chart ->
//            val entries1: MutableList<BarEntry> = ArrayList()
//            val entries2: MutableList<BarEntry> = ArrayList()
//            for (item in entries) {
//                entries1.add(BarEntry(item.period.toFloat(), item.amountLeft.toFloat()))
//                entries2.add(BarEntry(item.period.toFloat(), item.amount.toFloat()))
//            }
//            val groupSpace = 0.06f
//            val barSpace = 0.02f // x2 dataset
//            val barWidth = 0.45f // x2 dataset
//            // (0.02 + 0.45) * 2 + 0.06 = 1.00 -> interval per "group"
//            val barDataSet1 = BarDataSet(entries1, "Amount left")
//            barDataSet1.color = Color.rgb(107, 212, 224)
//            val barDataSet2 = BarDataSet(entries2, "Total payments")
//            barDataSet2.color = Color.rgb(18, 143, 181)
//            val barData = BarData(barDataSet1, barDataSet2)
//            barData.barWidth = barWidth // set the width of each bar
//            barData.setValueTextColor(textColor)
//            chart.data = barData
//            if (entries.isNotEmpty()) {
//                if (barData.dataSets.size > 1)
//                    chart.groupBars(
//                        entries[0].period.toFloat(),
//                        groupSpace,
//                        barSpace
//                    ) // perform the "explicit" grouping
//                chart.xAxis.axisMinimum = entries[0].period.toFloat()
//                chart.xAxis.axisMaximum = entries[entries.size - 1].period + 1.toFloat()
//                chart.animateXY(300, 300)
//            }
//            chart.invalidate()
//        }
//    )
}

@Preview
@Composable
private fun PreviewChartContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        val today = currentLocalDateTime().date
        ChartContent(
            entries = persistentListOf(
                LoanData(0, today, 10.0, 1000.0, 1000.0, 0.0),
                LoanData(1, today.plus(1, DateTimeUnit.MONTH), 10.0, 900.0, 1000.0, 50.0),
                LoanData(2, today.plus(2, DateTimeUnit.MONTH), 10.0, 800.0, 1000.0, 100.0),
            )
        )
    }
}
