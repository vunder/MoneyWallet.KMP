package ru.alexeystarchikov.moneywallet.reports.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import io.github.koalaplot.core.pie.BezierLabelConnector
import io.github.koalaplot.core.pie.CircularLabelPositionProvider
import io.github.koalaplot.core.pie.DefaultSlice
import io.github.koalaplot.core.pie.PieChart
import io.github.koalaplot.core.pie.PieLabelPlacement
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import io.github.koalaplot.core.util.generateHueColorPalette
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.report_view_pie_other
import moneywallet.reports.generated.resources.report_view_show_percent
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

@OptIn(ExperimentalKoalaPlotApi::class)
@Composable
fun ReportPieChartView(
    modifier: Modifier = Modifier,
//    title: String,
    list: ImmutableList<ChartItem>,
//    currency: Currency,
    onItemClick: (ChartItem) -> Unit
) {
    val otherItemText = stringResource(Res.string.report_view_pie_other)
    var showPercent by remember { mutableStateOf(false) }

    val total = list.sumBigDecimal { it.Value.abs() }
    var leftValue = BigDecimal.zero()
    val data = ArrayList<ChartItem>()
    for (item in list) {
        if (total.compareTo(BigDecimal.ZERO) != 0 && item.Value.abs()
                .divide(total).toFloat() > 0.01f
        )
            data.add(item)
        else
            leftValue = leftValue.add(item.Value.abs())
    }
    if (leftValue.compareTo(BigDecimal.ZERO) != 0)
        data.add(ChartItem(Value = leftValue, Title = otherItemText))

    val colors = generateHueColorPalette(data.size.coerceAtLeast(1))
//    val colors = VORDIPLOM_COLORS +
//            JOYFUL_COLORS +
//            COLORFUL_COLORS +
//            LIBERTY_COLORS +
//            PASTEL_COLORS +
//            Color(51, 181, 229)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        PieChart(
            modifier = Modifier.weight(1f),
            labelPositionProvider = CircularLabelPositionProvider(
                labelSpacing = 1.0f,
                labelPlacement = PieLabelPlacement.External
            ),
            holeSize = 0.58f,
            holeContent = {},
        ) {
            data.map { it.Value.abs().toFloat() }.forEachIndexed { index, f ->
                item(
                    value = f,
                    label = {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text =
                                    if (showPercent)
                                        currentPlatform.formatNumber(
                                            data[index].Value.divide(total).abs().toFloat() * 100
                                        ) + "%"
                                    else
                                        data[index].ValueText,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = data[index].Title,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    connector = { BezierLabelConnector(connectorColor = colors[index]) },
                    slice = {
                        DefaultSlice(
                            color = colors[index % colors.size],
                            hoverExpandFactor = 1.1f,
                            antiAlias = true,
                            clickable = false,
                            onClick = { onItemClick(data[index]) }
                        )
                    },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = showPercent,
                    onClick = { showPercent = !showPercent },
                    role = Role.Checkbox
                )
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = showPercent,
                onCheckedChange = null
            )
            Text(
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                text = stringResource(Res.string.report_view_show_percent)
            )
        }
    }
}

//private fun triggerPercents(
//    flag: Boolean,
//    chart: PieChart,
//    data: PieData?,
//    currency: Currency
//) {
//    chart.setUsePercentValues(flag)
//    data?.setValueFormatter(
//        if (flag)
//            PercentFormatter()
//        else
////                    IValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? -> currency.amountToText(BigDecimal.valueOf(value.toDouble())) }
//            CurrencyValueFormatter(currency)
//    )
//}
