package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import io.github.koalaplot.core.line.LinePlot
import io.github.koalaplot.core.style.LineStyle
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.Point
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.AccountChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

@OptIn(ExperimentalKoalaPlotApi::class, FormatStringsInDatetimeFormats::class)
@Composable
fun AccountBalanceLineChartView(
    modifier: Modifier,
    frequency: ReportFrequency,
    list: ImmutableList<ChartItem>,
//    currency: Currency
) {
    if (list.isEmpty())
        return

    val dateFormat = remember {
        when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> LocalDateTime.Format {
                byUnicodePattern(currentPlatform.shortDateFormat)
            }

            ReportFrequency.Month -> LocalDateTime.Format {
                monthName(MonthNames(currentPlatform.getShortMonthNames()))
                char(' ')
                yearTwoDigits(2000)
            }

            ReportFrequency.Year, ReportFrequency.CustomYear -> LocalDateTime.Format { year() }
        }
    }

    val data = list.map { it as AccountChartItem }
    val dates = data.maxBy { it.data.size }.data.map { dateFormat.format(it.Date) }
    val min = data.flatMap { it.data }.minOf { it.Value }.toFloat()
    val max = data.flatMap { it.data }.maxOf { it.Value }.toFloat()

    val colors = JOYFUL_COLORS
    XYGraph(
        modifier = modifier,
        xAxisModel = remember { CategoryAxisModel(dates) },
        yAxisModel = rememberFloatLinearAxisModel(min..max, minorTickCount = 0)
    ) {
        data.forEachIndexed { index, account ->
            LinePlot(
                account.data.map { item ->
                    Point(
                        dateFormat.format(item.Date),
                        item.Value.toFloat()
                    )
                },
                lineStyle = LineStyle(SolidColor(colors[index % colors.size]))
            )
        }
    }

//    AndroidView(
//        modifier = modifier,
//        factory = { context ->
//            LineChart(context).apply {
//                axisRight.isEnabled = false
//                axisLeft.valueFormatter = LargeValueFormatter()
////        xAxis.valueFormatter =
////            IAxisValueFormatter { value: Float, _: AxisBase? -> dateFormat?.format(value) }
//                xAxis.valueFormatter = DateTimeValueFormatter(dateFormat)
//                legend.isEnabled = true
//                description.isEnabled = false
//                animateX(500)
//                axisLeft.textColor = textColor
//                xAxis.textColor = textColor
//            }
//        },
//        update = { lineChart ->
//            lineChart.clear()
//            if (list.isNotEmpty() && list.first() is AccountChartItem) {
//                val lineData = LineData()
//                val colors = ColorTemplate.JOYFUL_COLORS
//                for (i in list.indices) {
//                    val accountChartItem = list[i] as AccountChartItem
//                    if (accountChartItem.data.isEmpty()) continue
//                    val accountEntries = accountChartItem.data.map {
//                        Entry(
//                            it.Date.toInstant(TimeZone.currentSystemDefault())
//                                .toEpochMilliseconds()
//                                .toFloat(),
//                            it.Value.toFloat()
//                        )
//                    }
//                    val accountDataSet = LineDataSet(accountEntries, accountChartItem.Title)
//                    accountDataSet.color = colors[i % colors.size]
//                    accountDataSet.setCircleColor(colors[i % colors.size])
//                    lineData.addDataSet(accountDataSet)
//                }
////                lineData.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? -> currency.amountToText(BigDecimal.valueOf(value.toDouble())) }
//                lineData.setValueFormatter(CurrencyValueFormatter(currency))
//                lineData.setValueTextColor(textColor)
//                lineChart.data = lineData
//                lineChart.invalidate()
//            }
//        }
//    )
}