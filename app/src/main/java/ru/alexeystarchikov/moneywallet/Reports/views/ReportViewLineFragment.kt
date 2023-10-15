package ru.alexeystarchikov.moneywallet.Reports.views

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.patrykandpatrick.vico.compose.axis.axisLabelComponent
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberTopAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.entryOf
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ReportViewLineFragment : ReportViewFragmentBase(), ReportLineView {

    // vico
    @Composable
    override fun ComposableContent() {
        val chartItems by viewModel.chartItems().collectAsState(initial = emptyList())
        val dataProducer = ChartEntryModelProducer(chartItems.mapIndexed { i, v ->
            entryOf(
                v.Date.time.toFloat(),
                v.Value.toFloat()
            )
        })

        val dateFormat: DateFormat? = when (viewModel.frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                DateFormat.getDateInstance(DateFormat.SHORT)

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.FiscalYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        val horizontalAxisValueFormatter =
            AxisValueFormatter<AxisPosition.Horizontal.Top> { value, _ ->
                dateFormat?.format(value.toLong()) ?: ""
            }

        Chart(
            chart = lineChart(),
            chartModelProducer = dataProducer,
            startAxis = rememberStartAxis(),
            topAxis = rememberTopAxis(valueFormatter = horizontalAxisValueFormatter)
        )
    }

//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        super.onViewCreated(view, savedInstanceState)
//
//        lifecycleScope.launch {
//            combine(
//                viewModel.chartItems(),
//                viewModel.reportCurrency(),
//                viewModel.reportTitle()
//            ) { list, currency, title -> Triple(list, currency, title) }
//                .filter { _binding != null }
//                .collect { (list, currency, title) ->
//                    binding.lineChart.clear()
//                    if (list.isNotEmpty()) {
//                        val entries = list.map { Entry(it.Date.time.toFloat(), it.Value.toFloat()) }
//                        val lineDataSet = LineDataSet(entries, title)
//                        lineDataSet.color = Color.rgb(107, 212, 224)
//                        val lineData = LineData(lineDataSet)
////                lineData.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? ->
////                    currency.amountToText(
////                        BigDecimal.valueOf(value.toDouble())
////                    )
////                }
//                        lineData.setValueFormatter(CurrencyValueFormatter(currency))
//                        lineData.setValueTextColor(getTextColor())
//                        binding.lineChart.data = lineData
//                        binding.lineChart.invalidate()
//                    }
//                }
//        }
//    }

//    private fun setupLineChart() {
//        binding.lineChart.axisRight.isEnabled = false
//        binding.lineChart.axisLeft.valueFormatter = LargeValueFormatter()
//        val dateFormat: DateFormat? = when (viewModel.frequency) {
//            ReportFrequency.Day, ReportFrequency.Week ->
//                DateFormat.getDateInstance(DateFormat.SHORT)
//
//            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
//            ReportFrequency.Year, ReportFrequency.FiscalYear ->
//                SimpleDateFormat("yyyy", Locale.getDefault())
//        }
////        binding.lineChart.xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? -> dateFormat?.format(value) }
//        binding.lineChart.xAxis.valueFormatter = DateTimeValueFormatter(dateFormat)
//        binding.lineChart.legend.isEnabled = false
//        binding.lineChart.description.isEnabled = false
//        binding.lineChart.animateX(500)
//        binding.lineChart.axisLeft.textColor = getTextColor()
//        binding.lineChart.xAxis.textColor = getTextColor()
//    }
}
