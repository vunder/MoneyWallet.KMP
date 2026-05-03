package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.koalaplot.core.ChartLayout
import io.github.koalaplot.core.Symbol
import io.github.koalaplot.core.bar.DefaultBar
import io.github.koalaplot.core.bar.StackedVerticalBarPlot
import io.github.koalaplot.core.bar.verticalSolidBar
import io.github.koalaplot.core.legend.FlowLegend2
import io.github.koalaplot.core.legend.LegendLocation
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.xygraph.AxisContent
import io.github.koalaplot.core.xygraph.CategoryAxisModel
import io.github.koalaplot.core.xygraph.XYGraph
import io.github.koalaplot.core.xygraph.rememberAxisStyle
import io.github.koalaplot.core.xygraph.rememberFloatLinearAxisModel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import moneywallet.loancalculator.generated.resources.Res
import moneywallet.loancalculator.generated.resources.loan_calculator_interest
import moneywallet.loancalculator.generated.resources.loan_calculator_principal
import nl.jacobras.humanreadable.HumanReadable
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

private val PrincipalColor = Color(0xFF2196F3)
private val InterestColor = Color(0xFFFF9800)
private val Colors = arrayOf(InterestColor, PrincipalColor)

@OptIn(ExperimentalKoalaPlotApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChartContent(
    entries: ImmutableList<LoanData>,
    modifier: Modifier = Modifier
) {
    val periods = entries.data.map { it.period }
    val maxPayment = entries.data.maxOfOrNull { it.paymentAmount }?.toFloat() ?: 1f

    ChartLayout(
        modifier = modifier,
        legend = { ChartLegend() },
        legendLocation = LegendLocation.TOP
    ) {
        XYGraph(
            xAxisModel = remember(entries.size) { CategoryAxisModel(periods) },
            yAxisModel = rememberFloatLinearAxisModel(
                if (maxPayment > 0f) 0f..maxPayment else 0f..1f
            ),
            xAxisContent = AxisContent(
                labels = {},
                title = {},
                style = rememberAxisStyle()
            ),
            yAxisContent = AxisContent(
                labels = {
                    val text = HumanReadable.abbreviation(it)
//                    val text = currentPlatform.formatNumber(it.toDouble())
                    Text(
                        text,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                },
                title = {},
                style = rememberAxisStyle()
            )
        ) {
            StackedVerticalBarPlot {
                series(verticalSolidBar(InterestColor)) {
                    entries.data.forEach { entry ->
                        item(entry.period, entry.interestAmount.toFloat()) { _, _, _ ->
                            DefaultBar(SolidColor(InterestColor))
                        }
                    }
                }
                series(verticalSolidBar(PrincipalColor)) {
                    entries.data.forEach { entry ->
                        item(entry.period, entry.principalAmount.toFloat()) { _, _, plotItem ->
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                                    TooltipAnchorPosition.Above
                                ),
                                tooltip = {
                                    PlainTooltip {
                                        Text(
                                            text = buildTooltipText(entries[plotItem.x]),
//                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                },
                                state = rememberTooltipState()
                            ) {
                                DefaultBar(SolidColor(PrincipalColor))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalKoalaPlotApi::class)
@Composable
private fun ChartLegend() {
    FlowLegend2(
        itemCount = 2,
        symbol = { Symbol(shape = RectangleShape, fillBrush = SolidColor(Colors[it])) },
        label = { Text(stringResource(if (it == 0) Res.string.loan_calculator_interest else Res.string.loan_calculator_principal)) }
    )
}

@Composable
private fun buildTooltipText(entry: LoanData): String {
    fun formatPercent(value: Double): String {
        val rounded = kotlin.math.round(value * 10) / 10
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }
    return buildString {
//        append("Payment: ${currentPlatform.formatNumber(entry.paymentAmount)} (100%)\n")
        append(entry.monthText)
        appendLine()
        append(
            stringResource(Res.string.loan_calculator_principal) + ": ${
                currentPlatform.formatNumber(
                    entry.principalAmount
                )
            } (${
                formatPercent(
                    entry.principalPercentage
                )
            }%)"
        )
        appendLine()
        append(
            stringResource(Res.string.loan_calculator_interest) + ": ${
                currentPlatform.formatNumber(
                    entry.interestAmount
                )
            } (${
                formatPercent(entry.interestPercentage)
            }%)"
        )
    }
}

@Preview
@Composable
private fun PreviewChartContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        val today = currentLocalDateTime().date
        ChartContent(
            entries = persistentListOf(
                LoanData(0, today, "May 2026", 10.0, 1.0, 9.0, 10.0, 0.0, 0.0),
                LoanData(
                    1,
                    today.plus(1, DateTimeUnit.MONTH),
                    "June 2026",
                    10.0,
                    3.0,
                    7.0,
                    30.0,
                    0.0,
                    0.0
                ),
                LoanData(
                    2,
                    today.plus(2, DateTimeUnit.MONTH),
                    "July 2026",
                    10.0,
                    5.0,
                    5.0,
                    40.0,
                    0.0,
                    0.0
                ),
            )
        )
    }
}
