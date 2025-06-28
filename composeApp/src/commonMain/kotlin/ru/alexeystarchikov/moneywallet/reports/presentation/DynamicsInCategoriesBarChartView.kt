package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.koalaplot.core.ChartLayout
import io.github.koalaplot.core.Symbol
import io.github.koalaplot.core.bar.DefaultVerticalBar
import io.github.koalaplot.core.bar.GroupedVerticalBarPlot
import io.github.koalaplot.core.gestures.GestureConfig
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
            yAxisLabels = { HumanReadable.abbreviation(it) },
            gestureConfig = GestureConfig(
                panXEnabled = true,
                panYEnabled = true,
                zoomXEnabled = true,
                zoomYEnabled = true,
                independentZoomEnabled = true
            )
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
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = it.months[index].ValueText,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Spacer(Modifier.size(10.dp))
                                                Text(
                                                    text = it.months[index].changeText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color =
                                                        if (it.months[index].isPositive)
                                                            ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountPositiveColor
                                                        else
                                                            ru.alexeystarchikov.moneywallet.presentation.ui.theme.AmountNegativeColor,
                                                )
                                            }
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
}