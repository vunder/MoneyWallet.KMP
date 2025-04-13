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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import io.github.koalaplot.core.pie.DefaultSlice
import io.github.koalaplot.core.pie.PieChart
import io.github.koalaplot.core.util.ExperimentalKoalaPlotApi
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.report_view_pie_other
import moneywallet.composeapp.generated.resources.report_view_show_percent
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem

@OptIn(ExperimentalKoalaPlotApi::class)
@Composable
fun ReportPieChartView(
    modifier: Modifier = Modifier,
//    title: String,
    list: ImmutableList<ChartItem>,
//    currency: Currency
) {
    val otherItemText = stringResource(Res.string.report_view_pie_other)
    var showPercent by remember { mutableStateOf(false) }

    val total = list.sumBigDecimal { it.Value.abs() }
    var leftValue = BigDecimal.ZERO
    val data = ArrayList<ChartItem>()
    for (item in list) {
        if (total.compareTo(BigDecimal.ZERO) != 0 && item.Value.abs()
                .divide(total, DecimalMode.US_CURRENCY).toFloat() > 0.01f
        )
            data.add(item)
        else
            leftValue = leftValue.add(item.Value.abs())
    }
    if (leftValue.compareTo(BigDecimal.ZERO) != 0)
        data.add(ChartItem(Value = leftValue, Title = otherItemText))


    val colors = VORDIPLOM_COLORS +
            JOYFUL_COLORS +
            COLORFUL_COLORS +
            LIBERTY_COLORS +
            PASTEL_COLORS +
            Color(51, 181, 229)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        PieChart(
            values = data.map { it.Value.toFloat() },
            label = { i ->
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text =
                            if (showPercent)
                                currentPlatform.formatNumber(
                                    data[i].Value.divide(
                                        total,
                                        DecimalMode.US_CURRENCY
                                    ).abs().toFloat() * 100
                                ) + "%"
                            else
                                data[i].ValueText,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(text = data[i].Title, style = MaterialTheme.typography.titleMedium)
                }
            },
            holeSize = 0.58f,
//            holeContent = {},
//            slice = { DefaultSlice(colors[it % colors.size]) }
        )


//        AndroidView(
//            modifier = Modifier
//                .fillMaxWidth()
//                .weight(1f),
//            factory = { context ->
//                PieChart(context).apply {
//                    description.isEnabled = false
//                    animateXY(500, 500)
//                    holeRadius = 58f
//                    transparentCircleRadius = 61f
//                    setExtraOffsets(15f, 0f, 15f, 0f)
//                    isDrawHoleEnabled = true
//                    setEntryLabelColor(textColor)
//                    legend.setDrawInside(false)
//                    legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
//                    legend.horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
//                    legend.orientation = Legend.LegendOrientation.VERTICAL
//                    legend.textColor = textColor
//                }
//            },
//            update = { pieChart ->
//                pieChart.clear()
//                if (list.isNotEmpty()) {
//                    var total = BigDecimal.ZERO
//                    for (item in list) {
//                        total = total.add(item.Value.abs())
//                    }
//                    var leftValue = BigDecimal.ZERO
//                    val entries: MutableList<PieEntry> = ArrayList()
//                    for (item in list) {
//                        if (total.compareTo(BigDecimal.ZERO) != 0 && item.Value.abs()
//                                .divide(total).toFloat() > 0.01f
//                        )
//                            entries.add(PieEntry(item.Value.abs().toFloat(), item.Title))
//                        else
//                            leftValue = leftValue.add(item.Value.abs())
//                    }
//                    if (leftValue.compareTo(BigDecimal.ZERO) != 0)
//                        entries.add(PieEntry(leftValue.toFloat(), otherItemText))
//                    val dataSet = PieDataSet(entries, title)
//                    val colors = ColorTemplate.VORDIPLOM_COLORS +
//                            ColorTemplate.JOYFUL_COLORS +
//                            ColorTemplate.COLORFUL_COLORS +
//                            ColorTemplate.LIBERTY_COLORS +
//                            ColorTemplate.PASTEL_COLORS +
//                            ColorTemplate.getHoloBlue()
//                    dataSet.colors = colors.toList()
//                    dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
//                    dataSet.xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
//                    dataSet.sliceSpace = 3f
//                    dataSet.selectionShift = 5f
//                    val pieData = PieData(dataSet)
//                    pieData.setValueTextColor(textColor)
//                    triggerPercents(showPercent, pieChart, pieData, currency)
//                    pieChart.data = pieData
//                    pieChart.highlightValues(null)
//                    pieChart.invalidate()
//                }
//            }
//        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = showPercent,
                    onClick = { showPercent = !showPercent },
                    role = Role.Checkbox
                )
                .padding(start = 8.dp, bottom = 8.dp),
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