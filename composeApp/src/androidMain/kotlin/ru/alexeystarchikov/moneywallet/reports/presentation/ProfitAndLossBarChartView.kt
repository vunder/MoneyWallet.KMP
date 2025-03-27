package ru.alexeystarchikov.moneywallet.reports.presentation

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
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.reports.views.CurrencyValueFormatter
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

private val LOSS_COLOR = Color.argb(0xCF, 0xFF, 0, 0)
private val PROFIT_COLOR = Color.argb(0xCF, 0, 0x80, 0)
private const val DIFF_ALPHA = 0xCF
private val DIFF_COLOR = Color.argb(DIFF_ALPHA, 0, 0, 0xFF)

@Composable
fun ProfitAndLossBarChartView(
    modifier: Modifier,
    title: String,
    frequency: ReportFrequency,
    list: ImmutableList<ChartItem>,
    currency: Currency
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val dateFormat: DateFormat = remember(frequency) {
        when (frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                DateFormat.getDateInstance(DateFormat.SHORT)

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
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
                            dateFormat.format(list[index].Date.toDate()) ?: ""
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
//                        BigDecimal.valueOf(value.doubleValue())
//                    )
//                }
                data.setValueFormatter(CurrencyValueFormatter(currency))
                chart.data = data
                chart.xAxis.axisMinimum = -0.5f
                chart.xAxis.axisMaximum = list.size - 0.5f
                chart.invalidate()
            }
        }
    )
}