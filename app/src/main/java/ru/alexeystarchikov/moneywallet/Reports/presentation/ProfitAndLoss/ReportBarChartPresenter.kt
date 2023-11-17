package ru.alexeystarchikov.moneywallet.Reports.presentation.ProfitAndLoss

import android.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.CombinedChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.CombinedData
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IFillFormatter
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.dataprovider.LineDataProvider
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.Reports.domain.CustomBarChartReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.views.CurrencyValueFormatter
import ru.alexeystarchikov.moneywallet.models.Currency
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ReportBarChartPresenter : CustomBarChartReportPresenter {
    @Composable
    override fun Render(
        modifier: Modifier,
        title: String,
        frequency: ReportFrequency,
        list: PersistentList<ChartItem>,
        reportCurrency: Currency
    ) {
        val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
        val dateFormat: DateFormat = remember(frequency) {
            when (frequency) {
                ReportFrequency.Day, ReportFrequency.Week ->
                    DateFormat.getDateInstance(DateFormat.SHORT)

                ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
                ReportFrequency.Year -> //, ReportFrequency.CustomYear ->
                    SimpleDateFormat("yyyy", Locale.getDefault())
            }
        }

        AndroidView(
            modifier = modifier,
            factory = { context ->
                CombinedChart(context).apply {
                    // draw bars behind lines
                    drawOrder = arrayOf(
                        CombinedChart.DrawOrder.BAR, CombinedChart.DrawOrder.LINE
                    )
                    axisRight.isEnabled = false
                    axisLeft.valueFormatter = LargeValueFormatter()
                    xAxis.granularity = 1f
                    legend.isEnabled = false
                    description.isEnabled = false
                    animateX(500)
                    axisLeft.textColor = textColor
                    xAxis.textColor = textColor
                }
            },
            update = { chart ->
                chart.clear()
                if (list.isNotEmpty() && list.first() is ProfitAndLossChartItem) {
                    chart.xAxis.valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            val index = value.toInt()
                            return if (index >= 0 && index < list.size)
                                dateFormat.format(list[index].Date) ?: ""
                            else ""
                        }
                    }

                    val data = CombinedData()
                    val plEntries: MutableList<BarEntry> = ArrayList()
                    val dEntries: MutableList<Entry> = ArrayList()
                    for ((index, item) in list.withIndex()) {
                        val plItem = item as ProfitAndLossChartItem
                        plEntries.add(
                            BarEntry(
                                index.toFloat(),
                                floatArrayOf(plItem.loss.toFloat(), plItem.profit.toFloat()),
                                plItem.Date
                            )
                        )
                        dEntries.add(Entry(index.toFloat(), plItem.Value.toFloat()))
                    }

                    //Profit & Loss
                    val set = BarDataSet(plEntries, title)
                    set.setColors(LOSS_COLOR, PROFIT_COLOR)
                    val barData = BarData(set)
                    barData.barWidth = 0.9f
                    data.setData(barData)

                    // Diff
                    val dSet = LineDataSet(dEntries, "Diff")
                    //                dSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                    dSet.color = DIFF_COLOR
                    dSet.fillColor = DIFF_COLOR
                    dSet.fillAlpha = DIFF_ALPHA
                    dSet.setDrawFilled(true)
                    dSet.fillFormatter =
                        IFillFormatter { _: ILineDataSet?, _: LineDataProvider? -> 0f }
                    val lineData = LineData(dSet)
                    lineData.setValueTextColor(textColor)
                    data.setData(lineData)
//                data.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? ->
//                    currency.amountToText(
//                        BigDecimal.valueOf(value.toDouble())
//                    )
//                }
                    data.setValueFormatter(CurrencyValueFormatter(reportCurrency))
                    chart.data = data
                    chart.xAxis.axisMinimum = -0.5f
                    chart.xAxis.axisMaximum = list.size - 0.5f
                    chart.invalidate()
                }
            }
        )
    }

    companion object {
        val LOSS_COLOR = Color.argb(0xCF, 0xFF, 0, 0)
        val PROFIT_COLOR = Color.argb(0xCF, 0, 0x80, 0)
        const val DIFF_ALPHA = 0xCF
        val DIFF_COLOR = Color.argb(DIFF_ALPHA, 0, 0, 0xFF)
    }
}
