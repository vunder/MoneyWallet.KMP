package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import io.github.koalaplot.core.bar.DefaultVerticalBar
import io.github.koalaplot.core.bar.VerticalBarPlot
import io.github.koalaplot.core.line.LinePlot
import io.github.koalaplot.core.style.LineStyle
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.AxisStyle
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.DefaultPoint
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.autoScaleXRange
import io.github.koalaplot.core.xygraph.autoScaleYRange
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import ru.alexeystarchikov.moneywallet.models.Category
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
        entries.data.minOf { it.amount },
        entries.data.minOf { it.amountLeft }
    ).toFloat()
    val max = maxOf(
        entries.data.maxOf { it.amount },
        entries.data.maxOf { it.amountLeft }
    ).toFloat()

    XYGraph(
        modifier = modifier,
        xAxisModel = remember(entries.size) { CategoryAxisModel(periods) },
        yAxisModel = rememberFloatLinearAxisModel(min..max),
        xAxisTitle = null,
        yAxisTitle = null,
        xAxisLabels = { "" },
        yAxisLabels = { currentPlatform.formatNumber(it) },
    ) {
        VerticalBarPlot(
            xData = periods,
            yData = entries.data.map { it.amountLeft.toFloat() },
            bar = {
                DefaultVerticalBar(SolidColor(Color(107, 212, 224)))
            }
        )
        VerticalBarPlot(
            xData = periods,
            yData = entries.data.map { it.amount.toFloat() },
            bar = {
                DefaultVerticalBar(SolidColor(Color(18, 143, 181)))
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