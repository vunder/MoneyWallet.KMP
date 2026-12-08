package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import io.github.koalaplot.core.gestures.GestureConfig
import io.github.koalaplot.core.line.LinePlot
import io.github.koalaplot.core.style.LineStyle
import io.github.koalaplot.core.util.generateHueColorPalette
import io.github.koalaplot.core.xygraph.AxisContent
import io.github.koalaplot.core.xygraph.Point
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberAxisStyle
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import io.github.koalaplot.core.xygraph.rememberLongLinearAxisModel
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.format.char
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import nl.jacobras.humanreadable.HumanReadable
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.NumberFormatter
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.IPercentageChange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.time.Instant

@OptIn(FormatStringsInDatetimeFormats::class)
@Composable
fun ReportLineChartView(
    modifier: Modifier = Modifier,
    frequency: ReportFrequency,
//    title: String,
    list: ImmutableList<ChartItem>,
    amount2Text: (BigDecimal) -> String,
    showTrendLine: Boolean = false,
    onExpandLeft: (() -> Unit)? = null
) {
    if (list.isEmpty())
        return

    val platform = koinInject<Platform>()
    val dateFormat = remember(frequency) {
        when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> {
                if (list.first().Date.year == list.last().Date.year)
                    LocalDateTime.Format {
                        day()
                        char('.')
                        monthNumber()
                    }
                else
                    LocalDateTime.Format { byUnicodePattern(platform.shortDateFormat) }
            }

            ReportFrequency.Month -> LocalDateTime.Format {
                monthName(MonthNames(platform.getShortMonthNames()))
                char(' ')
                yearTwoDigits(2000)
            }

            ReportFrequency.Year, ReportFrequency.CustomYear ->
                LocalDateTime.Format { year() }
        }
    }

    val dates = list
        .map { it.Date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds() }
        .toMutableList()
    val averageDifference = dates
        .mapIndexed { i, date -> if (i > 0) date - dates[i - 1] else 0 }
        .filter { it > 0 }
        .average()
        .toLong() / 2
    if (averageDifference > 0) {
        dates.add(0, dates[0] - averageDifference)
        dates.add(dates.size, dates.last() + averageDifference)
    }

    val minValue = list.minOfOrNull { it.Value }?.toFloat() ?: 0f
    val maxValue = list.maxOfOrNull { it.Value }?.toFloat() ?: 0f
    var max = maxValue + (maxValue - minValue) * 0.05f
    var min = (minValue - (maxValue - minValue) * 0.05f).coerceAtLeast(0f)
    if (min > max) {
        val x = max
        max = min
        min = x
    }
    if (min < 0 && max < 0) {
        max = 0f
    } else {
        min = min.coerceAtLeast(0f)
    }
    var decimalsInFormat = 0
    val minAbbreviation = HumanReadable.abbreviation(min)
    val maxAbbreviation = HumanReadable.abbreviation(max)
    val delta = (max - min) / list.size
    when {
        minAbbreviation.length == maxAbbreviation.length && minAbbreviation != maxAbbreviation -> {
            while (
                HumanReadable.abbreviation(min, decimalsInFormat) ==
                HumanReadable.abbreviation(min + delta, decimalsInFormat)
                ||
                HumanReadable.abbreviation(max, decimalsInFormat) ==
                HumanReadable.abbreviation(max + delta, decimalsInFormat)
            ) {
                ++decimalsInFormat
            }
        }

        minAbbreviation.length == 2 || maxAbbreviation.length == 2 -> decimalsInFormat = 1
    }

//    val color = Color(107, 212, 224)
    val color = remember { generateHueColorPalette(1)[0] }// JOYFUL_COLORS
    val dataPoints = remember(list) {
        list.map {
            Point(
                it.Date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds(),
                it.Value.toFloat()
            )
        }
    }
    val outlineColor = MaterialTheme.colorScheme.outline
    val hasPercentage = remember(list) { list.firstOrNull() is IPercentageChange }
    val percentageList = remember(list) { list.filterIsInstance<IPercentageChange>() }
    val pointColors = remember(list) {
        if (hasPercentage)
            percentageList.map { point ->
                if (point.isPositive)
                    AmountPositiveColor
                else
                    AmountNegativeColor
            }
        else
            dataPoints.mapIndexed { index, point ->
                when {
                    index == 0 -> color
                    point.y > dataPoints[index - 1].y -> AmountPositiveColor
                    point.y < dataPoints[index - 1].y -> AmountNegativeColor
                    else -> outlineColor
                }
            }
    }
    val pointColorsByX = remember(dataPoints, pointColors) {
        dataPoints.mapIndexed { index, point -> point.x to pointColors[index] }.toMap()
    }
    val trendPoints = remember(showTrendLine, dataPoints) {
        if (showTrendLine)
            buildTrendLinePoints(dataPoints)
        else
            emptyList()
    }
    val minimumEndXValue = dates.first() + 10
    Box(modifier = modifier) {
        XYGraph(
            xAxisModel = rememberLongLinearAxisModel(
                dates.first()..dates.last().coerceAtLeast(minimumEndXValue)
            ),// CategoryAxisModel(list.map { dateFormat.format(it.Date) }) },
            yAxisModel = rememberFloatLinearAxisModel(
                if (min == max)
                    min..(min + 1)
                else
                    min..max,
                minorTickCount = 0
            ),
            modifier = Modifier.fillMaxSize(),
            xAxisContent = AxisContent(
                labels = {
                    val text = dateFormat.format(
                        Instant.fromEpochMilliseconds(it)
                            .toLocalDateTime(TimeZone.currentSystemDefault())
                    )
                    Text(
                        text,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp),
                        textAlign = TextAlign.Center
                    )
                },
                title = {},
                style = rememberAxisStyle()
            ),
            yAxisContent = AxisContent(
                labels = {
                    val text = HumanReadable.abbreviation(it, decimalsInFormat)
                    Text(
                        text,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                },
                title = {},
                style = rememberAxisStyle()
            ),
//        xAxisLabels = {
//            dateFormat.format(
//                Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.currentSystemDefault())
//            )
//        },
//        xAxisTitle = null,
//        yAxisLabels = { HumanReadable.abbreviation(it) },
            gestureConfig = GestureConfig(
                panXEnabled = true,
                panYEnabled = true,
                zoomXEnabled = true,
                zoomYEnabled = true,
                independentZoomEnabled = true
            )
        ) {
            if (trendPoints.isNotEmpty()) {
                LinePlot(
                    data = trendPoints,
                    lineStyle = LineStyle(
                        brush = SolidColor(MaterialTheme.colorScheme.outline),
                        strokeWidth = 2.dp,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )
                )
            }

            LinePlot(
                data = dataPoints,
                lineStyle = LineStyle(
                    brush = SolidColor(color),
                    strokeWidth = 3.dp,
                    pathEffect = PathEffect.cornerPathEffect(30f)
                ),
                symbol = {
                    val pointColor = pointColorsByX[it.x] ?: color
                    Box(Modifier.drawBehind {
                        drawCircle(color = pointColor, radius = 10f, alpha = 0.5f)
                    }) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                TooltipAnchorPosition.Above
                            ),
                            tooltip = {
                                PlainTooltip {
                                    if (hasPercentage) {
                                        list
                                            .find { x ->
                                                x.Date.toInstant(TimeZone.currentSystemDefault())
                                                    .toEpochMilliseconds() == it.x
                                                        && x is IPercentageChange
                                                        && x.amountChangeText.isNotEmpty()
                                            }
                                            ?.let { item ->
                                                Text(
                                                    text = "${(item as IPercentageChange).amountChangeText} (${item.percentageChangeText})\n${
                                                        dateFormat.format(
                                                            item.Date
                                                        )
                                                    }",
                                                    textAlign = TextAlign.Center,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color =
                                                        if (item.isPositive)
                                                            AmountPositiveColor
                                                        else
                                                            AmountNegativeColor
                                                )
                                            }
                                    }
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            Text(
                                modifier = Modifier.padding(bottom = 30.dp),
                                text = amount2Text(BigDecimal.fromFloat(it.y)),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            )
        }
        if (onExpandLeft != null) {
            Text(
                text = "<",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .clickable(onClick = onExpandLeft)
                    .padding(8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun buildTrendLinePoints(points: List<Point<Long, Float>>): List<Point<Long, Float>> {
    if (points.size < 2)
        return emptyList()

    val meanX = points.map { it.x.toDouble() }.average()
    val meanY = points.map { it.y.toDouble() }.average()

    var numerator = 0.0
    var denominator = 0.0
    for (point in points) {
        val dx = point.x - meanX
        numerator += dx * (point.y - meanY)
        denominator += dx * dx
    }
    if (denominator == 0.0)
        return emptyList()

    val slope = numerator / denominator
    val intercept = meanY - slope * meanX

    return points.map {
        Point(
            x = it.x,
            y = (slope * it.x + intercept).toFloat()
        )
    }
}

@Preview
@Composable
private fun PreviewReportLineChartView() {
    KoinApplication(
        configuration = koinConfiguration {
            modules(module {
                single<Platform> {
                    object : Platform {
                        override val name: String = "Test"
                        override val deviceName: String = "Test"
                        override val platform: String = "Test"
                        override val language: String = "EN"
                        override val country: String = ""

                        override fun getShortWeekNames(): List<String> =
                            (1..7).map { it.toString() }

                        override fun getWeekNames(): List<String> = (1..7).map { it.toString() }

                        override fun getShortMonthNames(): List<String> =
                            (1..12).map { it.toString() }

                        override fun getMonthNames(): List<String> =
                            (1..12).map { it.toString() }

                        override val decimalSeparator: String = "."
                        override val groupingSeparator: String = " "
                        override val shortDateFormat: String = "dd.MM"
                        override val shortTimeFormat: String = "HH:mm"
                        override val firstDayOfWeek: Int = 1

                        override fun getFirstDayOfWeek(locale: String): Int = 1

                        override val timeZoneSeconds: Int = 0

                        override fun formatNumber(value: Float, digits: Int?): String =
                            value.toString()

                        override fun formatNumber(value: Double, digits: Int?): String =
                            value.toString()

                        override fun formatNumber(
                            value: Double,
                            decimalSeparator: Char,
                            groupingSeparator: Char
                        ): String = value.toString()

                        override fun getNumberFormatter(
                            decimalSeparator: Char,
                            groupingSeparator: Char
                        ): NumberFormatter {
                            TODO("Not yet implemented")
                        }

                    }
                }
            })
        }
    ) {
        AppTheme(useDarkTheme = isSystemInDarkTheme()) {
            ReportLineChartView(
                modifier = Modifier,
                frequency = ReportFrequency.Month,
                list = persistentListOf(
                    ChartItem(
                        Date = LocalDateTime(2025, 10, 1, 0, 0),
                        Value = BigDecimal.fromDouble(100.0)
                    ),
                    ChartItem(
                        Date = LocalDateTime(2025, 11, 1, 0, 0),
                        Value = BigDecimal.fromDouble(110.0)
                    ),
                    ChartItem(
                        Date = LocalDateTime(2025, 12, 1, 0, 0),
                        Value = BigDecimal.fromDouble(98.0)
                    ),
                    ChartItem(
                        Date = LocalDateTime(2026, 1, 1, 0, 0),
                        Value = BigDecimal.fromDouble(120.0)
                    )
                ),
                amount2Text = { it.toPlainString() }
            )
        }
    }
}
