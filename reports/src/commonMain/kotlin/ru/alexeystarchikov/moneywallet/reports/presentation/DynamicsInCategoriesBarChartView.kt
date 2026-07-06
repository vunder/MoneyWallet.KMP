package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.koalaplot.core.ChartLayout
import io.github.koalaplot.core.Symbol
import io.github.koalaplot.core.bar.DefaultBar
import io.github.koalaplot.core.bar.GroupedVerticalBarPlot
import io.github.koalaplot.core.gestures.GestureConfig
import io.github.koalaplot.core.legend.FlowLegend2
import io.github.koalaplot.core.legend.LegendLocation
import io.github.koalaplot.core.style.KoalaPlotTheme
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.AxisContent
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberAxisStyle
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import nl.jacobras.humanreadable.HumanReadable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem

@OptIn(ExperimentalKoalaPlotApi::class, ExperimentalMaterial3Api::class)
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
        .maxOfOrNull { it.Value.abs() }
        ?.toFloat() ?: 0f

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
            FlowLegend2(
                itemCount = data[0].months.size,
                symbol = {
                    Symbol(
                        shape = RectangleShape,
                        fillBrush = SolidColor(colors[it % colors.size])
                    )
                },
                label = { Text(data[0].months[it].Title) }
            )
        },
        legendLocation = LegendLocation.BOTTOM
    ) {
        XYGraph(
            modifier = Modifier.fillMaxSize(),
            xAxisModel = remember(list) { CategoryAxisModel(data.map { it.Title }) },
            yAxisModel = rememberFloatLinearAxisModel(0f..max, minorTickCount = 0),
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
                style = rememberAxisStyle()
            ),
            yAxisContent = AxisContent(
                labels = {
                    val text = HumanReadable.abbreviation(it)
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
            gestureConfig = GestureConfig(
                panXEnabled = true,
                panYEnabled = true,
                zoomXEnabled = true,
                zoomYEnabled = true,
                independentZoomEnabled = true
            )
        ) {
            GroupedVerticalBarPlot(animationSpec = KoalaPlotTheme.animationSpec) {
                data[0].months.indices.forEach { monthIndex ->
                    series {
                        data.forEach { categoryItem ->
                            item(
                                categoryItem.Title,
                                0f,
                                categoryItem.months[monthIndex].Value.abs().toFloat()
                            ) { _, _, _ ->
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                        TooltipAnchorPosition.Above
                                    ),
                                    tooltip = {
                                        PlainTooltip {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = categoryItem.months[monthIndex].Title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = categoryItem.months[monthIndex].ValueText,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                if (categoryItem.months[monthIndex].amountChangeText.isNotEmpty()) {
                                                    Text(
                                                        text = "${categoryItem.months[monthIndex].amountChangeText} (${categoryItem.months[monthIndex].percentageChangeText})",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color =
                                                            if (categoryItem.months[monthIndex].isPositive)
                                                                ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                                                            else
                                                                ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    state = rememberTooltipState()
                                ) {
                                    DefaultBar(
                                        brush = SolidColor(colors[monthIndex % colors.size]),
                                        shape = RectangleShape
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
