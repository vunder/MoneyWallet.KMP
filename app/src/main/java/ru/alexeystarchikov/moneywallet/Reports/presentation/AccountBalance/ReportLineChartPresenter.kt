package ru.alexeystarchikov.moneywallet.Reports.presentation.AccountBalance

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.collections.immutable.PersistentList
import ru.alexeystarchikov.moneywallet.Reports.domain.CustomLineChartReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.AccountChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.views.CurrencyValueFormatter
import ru.alexeystarchikov.moneywallet.Reports.views.DateTimeValueFormatter
import ru.alexeystarchikov.moneywallet.models.Currency
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ReportLineChartPresenter : CustomLineChartReportPresenter {
    @Composable
    override fun Render(
        modifier: Modifier,
        title: String,
        frequency: ReportFrequency,
        list: PersistentList<ChartItem>,
        reportCurrency: Currency
    ) {
        val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
        val dateFormat: DateFormat = remember {
            when (frequency) {
                ReportFrequency.Day, ReportFrequency.Week -> DateFormat.getDateInstance(
                    DateFormat.SHORT
                )

                ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
                ReportFrequency.Year -> //, ReportFrequency.CustomYear ->
                    SimpleDateFormat("yyyy", Locale.getDefault())
            }
        }

        AndroidView(
            modifier = modifier,
            factory = { context ->
                LineChart(context).apply {
                    axisRight.isEnabled = false
                    axisLeft.valueFormatter = LargeValueFormatter()
//        xAxis.valueFormatter =
//            IAxisValueFormatter { value: Float, _: AxisBase? -> dateFormat?.format(value) }
                    xAxis.valueFormatter = DateTimeValueFormatter(dateFormat)
                    legend.isEnabled = true
                    description.isEnabled = false
                    animateX(500)
                    axisLeft.textColor = textColor
                    xAxis.textColor = textColor
                }
            },
            update = { lineChart ->
                lineChart.clear()
                if (list.isNotEmpty() && list.first() is AccountChartItem) {
                    val lineData = LineData()
                    val colors = ColorTemplate.JOYFUL_COLORS
                    for (i in list.indices) {
                        val accountChartItem = list[i] as AccountChartItem
                        if (accountChartItem.data.isEmpty()) continue
                        val accountEntries = accountChartItem.data.map {
                            Entry(it.Date.time.toFloat(), it.Value.toFloat())
                        }
                        val accountDataSet = LineDataSet(accountEntries, accountChartItem.Title)
                        accountDataSet.color = colors[i % colors.size]
                        accountDataSet.setCircleColor(colors[i % colors.size])
                        lineData.addDataSet(accountDataSet)
                    }
//                lineData.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? -> currency.amountToText(BigDecimal.valueOf(value.toDouble())) }
                    lineData.setValueFormatter(CurrencyValueFormatter(reportCurrency))
                    lineData.setValueTextColor(textColor)
                    lineChart.data = lineData
                    lineChart.invalidate()
                }
            }
        )
    }
}
