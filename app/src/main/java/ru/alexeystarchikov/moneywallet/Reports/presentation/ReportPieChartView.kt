package ru.alexeystarchikov.moneywallet.Reports.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext

@Composable
fun ReportPieChartView(
    modifier: Modifier = Modifier,
    title: String,
    list: PersistentList<ChartItem>,
    currency: Currency
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val otherItemText = stringResource(id = R.string.report_view_pie_other)

    AndroidView(
        modifier = modifier,
        factory = { context ->
            PieChart(context).apply {
                description.isEnabled = false
                animateXY(500, 500)
                holeRadius = 58f
                transparentCircleRadius = 61f
                setExtraOffsets(15f, 0f, 15f, 0f)
                isDrawHoleEnabled = true
                setEntryLabelColor(textColor)
                legend.setDrawInside(false)
                legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
                legend.horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
                legend.orientation = Legend.LegendOrientation.VERTICAL
                legend.textColor = textColor
            }
        },
        update = { pieChart ->
            pieChart.clear()
            if (list.isNotEmpty()) {
                var total = BigDecimal.ZERO
                for (item in list) {
                    total = total.add(item.Value.abs())
                }
                var leftValue = BigDecimal.ZERO
                val entries: MutableList<PieEntry> = ArrayList()
                for (item in list) {
                    if (total.compareTo(BigDecimal.ZERO) != 0 && item.Value.abs()
                            .divide(total, MathContext.DECIMAL128).toFloat() > 0.01f
                    )
                        entries.add(PieEntry(item.Value.abs().toFloat(), item.Title))
                    else
                        leftValue = leftValue.add(item.Value.abs())
                }
                if (leftValue.compareTo(BigDecimal.ZERO) != 0)
                    entries.add(PieEntry(leftValue.toFloat(), otherItemText))
                val dataSet = PieDataSet(entries, title)
                val colors = ColorTemplate.VORDIPLOM_COLORS +
                        ColorTemplate.JOYFUL_COLORS +
                        ColorTemplate.COLORFUL_COLORS +
                        ColorTemplate.LIBERTY_COLORS +
                        ColorTemplate.PASTEL_COLORS +
                        ColorTemplate.getHoloBlue()
                dataSet.colors = colors.toList()
                dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
                dataSet.xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
                dataSet.sliceSpace = 3f
                dataSet.selectionShift = 5f
                val pieData = PieData(dataSet)
                pieData.setValueTextColor(textColor)
//                triggerPercents(showPercent, pieChart, pieData, currency)
                pieChart.data = pieData
                pieChart.highlightValues(null)
                pieChart.invalidate()
            }
        }
    )
}
