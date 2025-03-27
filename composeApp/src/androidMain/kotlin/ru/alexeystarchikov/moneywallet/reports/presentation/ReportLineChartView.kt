package ru.alexeystarchikov.moneywallet.reports.presentation

import android.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.LargeValueFormatter
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.reports.views.CurrencyValueFormatter
import ru.alexeystarchikov.moneywallet.reports.views.DateTimeValueFormatter
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ReportLineChartView(
    modifier: Modifier = Modifier,
    frequency: ReportFrequency,
    title: String,
    list: ImmutableList<ChartItem>,
    currency: Currency
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()

    AndroidView(
        modifier = modifier,
        factory = { context ->
            com.github.mikephil.charting.charts.LineChart(context).apply {
                axisRight.isEnabled = false
                axisLeft.valueFormatter = LargeValueFormatter()
                val dateFormat: DateFormat = when (frequency) {
                    ReportFrequency.Day, ReportFrequency.Week ->
                        DateFormat.getDateInstance(DateFormat.SHORT)

                    ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
                    ReportFrequency.Year, ReportFrequency.CustomYear ->
                        SimpleDateFormat("yyyy", Locale.getDefault())
                }

                xAxis.valueFormatter = DateTimeValueFormatter(dateFormat)
                legend.isEnabled = false
                description.isEnabled = false
                animateX(500)
                axisLeft.textColor = textColor
                xAxis.textColor = textColor
            }
        },
        update = { lineChart ->
            lineChart.clear()
            if (list.isNotEmpty()) {
                val entries = list.map { Entry(it.Date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds().toFloat(), it.Value.toFloat()) }
                val lineDataSet = LineDataSet(entries, title)
                lineDataSet.color = Color.rgb(107, 212, 224)
                val lineData = LineData(lineDataSet)
//                lineData.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? ->
//                    currency.amountToText(
//                        BigDecimal.valueOf(value.toDouble())
//                    )
//                }
                lineData.setValueFormatter(CurrencyValueFormatter(currency))
                lineData.setValueTextColor(textColor)
                lineChart.data = lineData
                lineChart.invalidate()
            }
        }
    )
}
