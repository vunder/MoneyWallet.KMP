package ru.alexeystarchikov.moneywallet.Reports.views

import android.text.TextUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberTopAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.component.marker.markerComponent
import com.patrykandpatrick.vico.compose.component.shapeComponent
import com.patrykandpatrick.vico.compose.component.textComponent
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.component.shape.LineComponent
import com.patrykandpatrick.vico.core.component.shape.ShapeComponent
import com.patrykandpatrick.vico.core.component.shape.Shapes
import com.patrykandpatrick.vico.core.component.shape.shader.ComponentShader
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
            entryOf(i.toFloat(), v.Value.toFloat())
        })

        val dateFormat = when (viewModel.frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                DateFormat.getDateInstance(DateFormat.SHORT)

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.FiscalYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }

        val xValues = chartItems
            .mapIndexed { index, chartItem -> Pair(index.toFloat(), dateFormat.format(chartItem.Date)) }
            .associate { it }
        val horizontalAxisValueFormatter =
            AxisValueFormatter<AxisPosition.Horizontal.Top> { value, _ -> xValues[value] ?: "" }
        val marker = markerComponent(
            label = textComponent(
                color = Color.Black,
                textSize = 14.sp,
                typeface = android.graphics.Typeface.DEFAULT_BOLD,
                ellipsize = TextUtils.TruncateAt.END
            ),
            indicator = shapeComponent(
                color = Color.Black,
                dynamicShader = ComponentShader(ShapeComponent(Shapes.pillShape, android.graphics.Color.DKGRAY), componentSizeDp = 4f),
                strokeWidth = 1.dp,
                strokeColor = Color.Black,
            ),
            guideline = LineComponent(
                color = android.graphics.Color.BLACK,
                thicknessDp = 2f,
                shape = Shapes.roundedCornerShape(allPercent = 40),
            )
        )

        Chart(
            chart = lineChart(),
            chartModelProducer = dataProducer,
            startAxis = rememberStartAxis(),
            topAxis = rememberTopAxis(
                valueFormatter = horizontalAxisValueFormatter
            ),
            marker = marker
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
