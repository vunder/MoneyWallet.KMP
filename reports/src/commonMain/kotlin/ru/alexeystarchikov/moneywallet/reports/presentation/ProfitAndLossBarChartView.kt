package ru.alexeystarchikov.moneywallet.reports.presentation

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
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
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
import io.github.koalaplot.core.bar.DefaultBar
import io.github.koalaplot.core.bar.VerticalBarPlot
import io.github.koalaplot.core.gestures.GestureConfig
import io.github.koalaplot.core.line.AreaBaseline
import io.github.koalaplot.core.line.AreaPlot
import io.github.koalaplot.core.style.AreaStyle
import io.github.koalaplot.core.style.LineStyle
import io.github.koalaplot.core.xygraph.AxisContent
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.Point
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberAxisStyle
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
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration
import kotlin.math.absoluteValue

private val LOSS_COLOR = Color(0xFF, 0, 0, 0xCF)
private val PROFIT_COLOR = Color(0, 0x80, 0, 0xCF)
private val DIFF_COLOR = Color(0, 0, 0xFF, 0xCF)

@OptIn(FormatStringsInDatetimeFormats::class)
@Composable
fun ProfitAndLossBarChartView(
    modifier: Modifier,
//    title: String,
    frequency: ReportFrequency,
    list: ImmutableList<ChartItem>,
    amount2Text: (BigDecimal) -> String,
    onExpandLeft: (() -> Unit)? = null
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
    val minValue = minOf(
        data.minOf { it.profit },
        data.minOf { it.loss }
    ).toFloat()
    val maxValue = maxOf(
        data.maxOf { it.profit },
        data.maxOf { it.loss }
    ).toFloat()
    val min = minValue - (maxValue - minValue) * 0.025f
    val max = maxValue + (maxValue - minValue) * 0.025f
    var decimalsInFormat = 0
    val minAbbreviation = HumanReadable.abbreviation(minValue)
    val maxAbbreviation = HumanReadable.abbreviation(maxValue)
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

    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val deviceConfiguration = DeviceConfiguration.fromWindowSizeClass(windowSizeClass)
    Box(modifier = modifier) {
        XYGraph(
            modifier = Modifier.fillMaxSize(),
            xAxisModel = remember(list) { CategoryAxisModel(dates) },
            yAxisModel = rememberFloatLinearAxisModel(
                if (min == max)
                    min..(min + 1)
                else
                    min..max,
                minorTickCount = 0
            ),
            xAxisContent = AxisContent(
                labels = {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp),
                        textAlign = TextAlign.Center
                    )
                },
                title = {},
                style = rememberAxisStyle(labelRotation = if (deviceConfiguration == DeviceConfiguration.DESKTOP || deviceConfiguration == DeviceConfiguration.TABLET_LANDSCAPE) 0 else 90)
            ),
            yAxisContent = AxisContent(
                labels = @Composable {
                    val text = HumanReadable.abbreviation(it.absoluteValue, decimalsInFormat)
                    Text(
                        if (it < 0)
                            "-$text"
                        else
                            text,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                },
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
            VerticalBarPlot {
                dates.forEachIndexed { dateIndex, date ->
                    item(date, 0f, data[dateIndex].profit.floatValue(false)) { _, _, plotItem ->
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                TooltipAnchorPosition.Above
                            ),
                            tooltip = {
                                PlainTooltip {
                                    Text(
                                        text = "${amount2Text(BigDecimal.fromFloat(plotItem.y.end))}\n${plotItem.x}",
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            DefaultBar(
                                brush = SolidColor(PROFIT_COLOR),
                                shape = RectangleShape
                            )
                        }
                    }
                }
            }
            VerticalBarPlot {
                dates.forEachIndexed { dateIndex, date ->
                    item(date, 0f, data[dateIndex].loss.floatValue(false)) { _, _, plotItem ->
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                TooltipAnchorPosition.Below
                            ),
                            tooltip = {
                                PlainTooltip {
                                    Text(
                                        text = "${amount2Text(BigDecimal.fromFloat(plotItem.y.end))}\n${plotItem.x}",
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            DefaultBar(
                                brush = SolidColor(LOSS_COLOR),
                                shape = RectangleShape
                            )
                        }
                    }
                }
            }

            val areaData = dates.mapIndexed { index, s -> Point(s, data[index].Value.toFloat()) }
            AreaPlot(
                data = areaData,
                lineStyle = LineStyle(
                    brush = SolidColor(DIFF_COLOR),
                    strokeWidth = 2.dp,
                    pathEffect = PathEffect.cornerPathEffect(30f)
                ),
                areaStyle = AreaStyle(
                    brush = SolidColor(DIFF_COLOR),
                    alpha = 0.5f,
                ),
                areaBaseline = AreaBaseline.HorizontalLine(0f),
                symbol = {
                    Box(Modifier.drawBehind {
                        drawCircle(color = DIFF_COLOR, radius = 10f, alpha = 0.5f)
                    }) {
                        Text(
                            modifier = Modifier.padding(bottom = 30.dp),
                            text = amount2Text(BigDecimal.fromFloat(it.y)),
                            style = MaterialTheme.typography.bodySmall
                        )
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
