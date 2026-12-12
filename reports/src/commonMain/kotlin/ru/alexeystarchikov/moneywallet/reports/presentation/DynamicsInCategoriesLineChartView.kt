package ru.alexeystarchikov.moneywallet.reports.presentation

import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import io.github.koalaplot.core.ChartLayout
import io.github.koalaplot.core.Symbol
import io.github.koalaplot.core.gestures.GestureConfig
import io.github.koalaplot.core.legend.FlowLegend
import io.github.koalaplot.core.legend.LegendLocation
import io.github.koalaplot.core.line.LinePlot
import io.github.koalaplot.core.style.LineStyle
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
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
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.time.Instant

@OptIn(ExperimentalKoalaPlotApi::class, FormatStringsInDatetimeFormats::class)
@Composable
fun DynamicsInCategoriesLineChartView(
    modifier: Modifier,
    frequency: ReportFrequency,
    list: ImmutableList<ChartItem>,
    amount2Text: (BigDecimal) -> String,
    onExpandLeft: (() -> Unit)? = null
) {
    if (list.isEmpty())
        return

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
                    LocalDateTime.Format { byUnicodePattern(currentPlatform.shortDateFormat) }
            }

            ReportFrequency.Month -> LocalDateTime.Format {
                monthName(MonthNames(currentPlatform.getShortMonthNames()))
                char(' ')
                yearTwoDigits(2000)
            }

            ReportFrequency.Year, ReportFrequency.CustomYear -> LocalDateTime.Format { year() }
        }
    }

    // Each category's running total line; categories with no amounts yet have no points.
    val data = list.map { (it as DynamicsInCategoryChartItem).runningTotal }
        .filter { it.data.isNotEmpty() }
    if (data.isEmpty())
        return
    val dates = data
        .maxBy { it.data.size }
        .data
        .map {
            it.Date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        }
        .toMutableList()
    if (dates.isEmpty())
        return

    val averageDifference = dates
        .mapIndexed { i, date -> if (i > 0) date - dates[i - 1] else 0 }
        .filter { it > 0 }
        .average()
        .toLong() / 2
    if (averageDifference > 0) {
        dates.add(0, dates[0] - averageDifference)
        dates.add(dates.size, dates.last() + averageDifference)
    }

    // Plotted as positive values, like the bar chart.
    val minValue = data.flatMap { it.data }.minOfOrNull { it.Value.abs() }?.toFloat() ?: 0f
    val maxValue = data.flatMap { it.data }.maxOfOrNull { it.Value.abs() }?.toFloat() ?: 0f
    var max = maxValue + (maxValue - minValue) * 0.05f
    var min = (minValue - (maxValue - minValue) * 0.05f)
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

    val colors = generateHueColorPalette(data.size.coerceAtLeast(1))// JOYFUL_COLORS
    val minimumEndXValue = dates.first() + 10
    Box(modifier = modifier) {
        ChartLayout(
            modifier = Modifier.fillMaxSize(),
            legend = {
                FlowLegend(
                    itemCount = data.size,
                    symbol = { Symbol(shape = RectangleShape, fillBrush = SolidColor(colors[it])) },
                    label = { Text(data[it].Title) }
                )
            },
            legendLocation = LegendLocation.BOTTOM
        ) {
            XYGraph(
                modifier = Modifier.fillMaxSize(),
                xAxisModel = rememberLongLinearAxisModel(
                    dates.first()..dates.last().coerceAtLeast(minimumEndXValue)
                ),//remember(list) { CategoryAxisModel(dates) },
                yAxisModel = rememberFloatLinearAxisModel(
                    if (min == max)
                        min..(min + 1)
                    else
                        min..max,
                    minorTickCount = 0
                ),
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
//            xAxisLabels = {
//                dateFormat.format(
//                    Instant.fromEpochMilliseconds(it)
//                        .toLocalDateTime(TimeZone.currentSystemDefault())
//                )
//            },
//            xAxisTitle = null,
//            yAxisLabels = { HumanReadable.abbreviation(it) },
                gestureConfig = GestureConfig(
                    panXEnabled = true,
                    panYEnabled = true,
                    zoomXEnabled = true,
                    zoomYEnabled = true,
                    independentZoomEnabled = true
                )
            ) {
                data.forEachIndexed { index, account ->
                    LinePlot(
                        data = account.data.map { item ->
                            Point(
                                item.Date.toInstant(TimeZone.currentSystemDefault())
                                    .toEpochMilliseconds(),
                                item.Value.abs().toFloat()
                            )
                        },
                        lineStyle = LineStyle(
                            brush = SolidColor(colors[index % colors.size]),
                            strokeWidth = 3.dp,
                            pathEffect = PathEffect.cornerPathEffect(30f)
                        ),
                        symbol = {
                            Box(Modifier.drawBehind {
                                drawCircle(
                                    color = colors[index % colors.size],
                                    radius = 10f,
                                    alpha = 0.4f
                                )
                            }) {
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                        TooltipAnchorPosition.Above
                                    ),
                                    tooltip = {
                                        PlainTooltip {
                                            data[index].data.find { x ->
                                                x.Date.toInstant(TimeZone.currentSystemDefault())
                                                    .toEpochMilliseconds() == it.x
                                            }?.let { item ->
                                                Text(
                                                    modifier = Modifier.background(Color.Transparent),
                                                    text = listOfNotNull(
                                                        data[index].Title,
                                                        item.ValueText,
                                                        "${item.amountChangeText} (${item.percentageChangeText})"
                                                            .takeIf { item.amountChangeText.isNotEmpty() },
                                                        dateFormat.format(item.Date)
                                                    ).joinToString("\n"),
                                                    textAlign = TextAlign.Center,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color =
                                                        if (item.isPositive)
                                                            ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                                                        else
                                                            ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor
                                                )
                                            }
                                        }
                                    },
                                    state = rememberTooltipState()
                                ) {
                                    Text(
                                        modifier = Modifier
                                            .padding(bottom = 30.dp),
                                        // Exact calculated value, not the plotted float.
                                        text = data[index].data.find { x ->
                                            x.Date.toInstant(TimeZone.currentSystemDefault())
                                                .toEpochMilliseconds() == it.x
                                        }?.ValueText ?: amount2Text(BigDecimal.fromFloat(it.y)),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    )
                }
            }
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
