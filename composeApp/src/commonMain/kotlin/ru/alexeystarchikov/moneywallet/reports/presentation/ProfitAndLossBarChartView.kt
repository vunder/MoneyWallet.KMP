package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import io.github.koalaplot.core.bar.VerticalBarPlot
import io.github.koalaplot.core.bar.solidBar
import io.github.koalaplot.core.line.AreaBaseline
import io.github.koalaplot.core.line.AreaPlot
import io.github.koalaplot.core.style.AreaStyle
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
import nl.jacobras.humanreadable.HumanReadable
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency

private val LOSS_COLOR = Color(0xFF, 0, 0, 0xCF)
private val PROFIT_COLOR = Color(0, 0x80, 0, 0xCF)
private val DIFF_COLOR = Color(0, 0, 0xFF, 0xCF)

@OptIn(ExperimentalKoalaPlotApi::class, FormatStringsInDatetimeFormats::class)
@Composable
fun ProfitAndLossBarChartView(
    modifier: Modifier,
//    title: String,
    frequency: ReportFrequency,
    list: ImmutableList<ChartItem>,
//    currency: Currency
) {
    if (list.isEmpty())
        return

    val platform = koinInject<Platform>()
    val dateFormat = remember(frequency) {
        when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                LocalDateTime.Format { byUnicodePattern(platform.shortDateFormat) }

            ReportFrequency.Month -> LocalDateTime.Format {
                monthName(MonthNames(platform.getShortMonthNames()))
                char(' ')
                yearTwoDigits(2000)
            }

            ReportFrequency.Year, ReportFrequency.CustomYear ->
                LocalDateTime.Format { year() }
        }
    }

    val dates = list.map { dateFormat.format(it.Date) }
    val data = list.map { it as ProfitAndLossChartItem }
    val min = minOf(
        data.minOf { it.profit },
        data.minOf { it.loss }
    ).toFloat()
    val max = maxOf(
        data.maxOf { it.profit },
        data.maxOf { it.loss }
    ).toFloat()

    XYGraph(
        modifier = modifier,
        xAxisModel = remember { CategoryAxisModel(dates) },
        yAxisModel = rememberFloatLinearAxisModel(min..max, minorTickCount = 0),
        yAxisLabels = { HumanReadable.abbreviation(it) }
    ) {
        VerticalBarPlot {
            dates.forEachIndexed { dateIndex, date ->
                item(date, 0f, data[dateIndex].profit.floatValue(false), solidBar(PROFIT_COLOR))
            }
        }
        VerticalBarPlot {
            dates.forEachIndexed { dateIndex, date ->
                item(date, 0f, data[dateIndex].loss.floatValue(false), solidBar(LOSS_COLOR))
            }
        }

        val areaData = dates.mapIndexed { index, s -> Point(s, data[index].Value.toFloat()) }
        AreaPlot(
            data = areaData,
            lineStyle = LineStyle(brush = SolidColor(DIFF_COLOR), strokeWidth = 2.dp),
            areaStyle = AreaStyle(
                brush = SolidColor(DIFF_COLOR),
                alpha = 0.5f,
            ),
            areaBaseline = AreaBaseline.ConstantLine(0f)
        )
    }
}