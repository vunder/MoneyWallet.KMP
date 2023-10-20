package ru.alexeystarchikov.moneywallet.Reports.views

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.LargeValueFormatter
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewLineBinding
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ReportViewLineFragment : ReportViewFragmentBase(), ReportLineView {

    private var _binding: FragmentReportViewLineBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewLineBinding.inflate(inflater, container, false)
        setupLineChart()
        return binding.root
    }

    // vico
//    @Composable
//    override fun ComposableContent() {
//        val chartItems by viewModel.chartItems().collectAsState(initial = emptyList())
//        val dataProducer = ChartEntryModelProducer(chartItems.mapIndexed { i, v ->
//            entryOf(i.toFloat(), v.Value.toFloat())
//        })
//
//        val dateFormat = when (viewModel.frequency) {
//            ReportFrequency.Day, ReportFrequency.Week ->
//                DateFormat.getDateInstance(DateFormat.SHORT)
//
//            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
//            ReportFrequency.Year, ReportFrequency.FiscalYear ->
//                SimpleDateFormat("yyyy", Locale.getDefault())
//        }
//
//        val xValues = chartItems
//            .mapIndexed { index, chartItem -> Pair(index.toFloat(), dateFormat.format(chartItem.Date)) }
//            .associate { it }
//        val horizontalAxisValueFormatter =
//            AxisValueFormatter<AxisPosition.Horizontal.Top> { value, _ -> xValues[value] ?: "" }
//        val marker = markerComponent(
//            label = textComponent(
//                color = Color.Black,
//                textSize = 14.sp,
//                typeface = android.graphics.Typeface.DEFAULT_BOLD,
//                ellipsize = TextUtils.TruncateAt.END
//            ),
//            indicator = shapeComponent(
//                color = Color.Black,
//                dynamicShader = ComponentShader(ShapeComponent(Shapes.pillShape, android.graphics.Color.DKGRAY), componentSizeDp = 4f),
//                strokeWidth = 1.dp,
//                strokeColor = Color.Black,
//            ),
//            guideline = LineComponent(
//                color = android.graphics.Color.BLACK,
//                thicknessDp = 2f,
//                shape = Shapes.roundedCornerShape(allPercent = 40),
//            )
//        )
//
//        Chart(
//            chart = lineChart(),
//            chartModelProducer = dataProducer,
//            startAxis = rememberStartAxis(),
//            topAxis = rememberTopAxis(
//                valueFormatter = horizontalAxisValueFormatter
//            ),
//            marker = marker
//        )
//    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            combine(
                viewModel.chartItems(),
                viewModel.reportCurrency(),
                viewModel.reportTitle()
            ) { list, currency, title -> Triple(list, currency, title) }
                .filter { _binding != null }
                .collect { (list, currency, title) ->
                    binding.lineChart.clear()
                    if (list.isNotEmpty()) {
                        val entries = list.map { Entry(it.Date.time.toFloat(), it.Value.toFloat()) }
                        val lineDataSet = LineDataSet(entries, title)
                        lineDataSet.color = Color.rgb(107, 212, 224)
                        val lineData = LineData(lineDataSet)
//                lineData.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? ->
//                    currency.amountToText(
//                        BigDecimal.valueOf(value.toDouble())
//                    )
//                }
                        lineData.setValueFormatter(CurrencyValueFormatter(currency))
                        lineData.setValueTextColor(getTextColor())
                        binding.lineChart.data = lineData
                        binding.lineChart.invalidate()
                    }
                }
        }
    }

    private fun setupLineChart() {
        binding.lineChart.axisRight.isEnabled = false
        binding.lineChart.axisLeft.valueFormatter = LargeValueFormatter()
        val dateFormat: DateFormat? = when (viewModel.frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                DateFormat.getDateInstance(DateFormat.SHORT)

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.FiscalYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
//        binding.lineChart.xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? -> dateFormat?.format(value) }
        binding.lineChart.xAxis.valueFormatter = DateTimeValueFormatter(dateFormat)
        binding.lineChart.legend.isEnabled = false
        binding.lineChart.description.isEnabled = false
        binding.lineChart.animateX(500)
        binding.lineChart.axisLeft.textColor = getTextColor()
        binding.lineChart.xAxis.textColor = getTextColor()
    }
}
