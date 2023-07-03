package ru.alexeystarchikov.moneywallet.Reports.views

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.utils.ViewPortHandler
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.DynamicsInCategoryChartItem
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewBarDynamicsInCategoriesBinding

class DynamicsInCategoriesReportViewBarFragment : ReportViewFragmentBase(), ReportBarView {
    private var _binding: FragmentReportViewBarDynamicsInCategoriesBinding? = null
    private val binding get() = _binding!!
    private lateinit var reportList: List<ChartItem>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding =
            FragmentReportViewBarDynamicsInCategoriesBinding.inflate(inflater, container, false)
        setupChart()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            viewModel.chartItems().collect { list: List<ChartItem> ->
                reportList = list
                binding.chart.clear()
                if (list.isNotEmpty()) {
                    val barData = BarData()
                    val colors = intArrayOf(
                        Color.parseColor("#F44336"),
                        Color.parseColor("#3F51B5"),
                        Color.parseColor("#009688"),
                        Color.parseColor("#FFEB3B"),
                        Color.parseColor("#795548"),
                        Color.parseColor("#E91E63"),
                        Color.parseColor("#2196F3"),
                        Color.parseColor("#4CAF50"),
                        Color.parseColor("#FFC107"),
                        Color.parseColor("#9E9E9E"),
                        Color.parseColor("#9C27B0"),
                        Color.parseColor("#03A9F4"),
                        Color.parseColor("#8BC34A"),
                        Color.parseColor("#FF9800")
                    )
                    for (i in (list[0] as DynamicsInCategoryChartItem).months.indices) {
                        val entries = list.map { it as DynamicsInCategoryChartItem }.map {
                            BarEntry(
                                i.toFloat(),
                                it.months[i].Value.abs().toFloat() + 1,
                                it.months[i]
                            )
                        }
                        val dataSet = BarDataSet(
                            entries,
                            (list[0] as DynamicsInCategoryChartItem).months[i].Title
                        )
                        dataSet.color = colors[barData.dataSetCount % colors.size]
                        barData.addDataSet(dataSet)
                    }
                    val di = list[0] as DynamicsInCategoryChartItem
                    barData.barWidth = 0.8f / di.months.size
                    barData.setValueFormatter(object : LargeValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            return ""
                        }
//                        override fun getFormattedValue(
//                            value: Float,
//                            entry: Entry,
//                            dataSetIndex: Int,
//                            viewPortHandler: ViewPortHandler
//                        ): String {
////                        ChartItem ci = (ChartItem) entry.getData();
////                        return super.getFormattedValue(ci.Value.floatValue(), entry, dataSetIndex, viewPortHandler);
//                            // Empty string to hide values
//                            return ""
//                        }
                    })
                    binding.chart.data = barData
                    if (barData.dataSets.size > 1) {
                        binding.chart.groupBars(0f, 0.2f, 0f)
                    }
                    binding.chart.xAxis.axisMinimum = 0f
                    binding.chart.xAxis.axisMaximum = list.size.toFloat()
                    binding.chart.invalidate() // refresh
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupChart() {
        binding.chart.axisRight.isEnabled = false
        binding.chart.axisLeft.valueFormatter = LargeValueFormatter()
//        binding.chart.xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
//            val index = value.toInt()
//            if (::reportList.isInitialized && index >= 0 && index < reportList.size) reportList[index].Title else ""
//        }
        binding.chart.xAxis.valueFormatter = XAxisFormatter(this)
        binding.chart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        binding.chart.xAxis.setCenterAxisLabels(true)
        binding.chart.xAxis.granularity = 1f
        binding.chart.legend.isEnabled = true
        binding.chart.description.isEnabled = false
        binding.chart.animateX(500)
        val mv = TitleValueMarkerView(context)
        mv.chartView = binding.chart // For bounds control
        binding.chart.marker = mv // Set the marker to the chart
        binding.chart.axisLeft.textColor = getTextColor()
        binding.chart.xAxis.textColor = getTextColor()
    }

    class XAxisFormatter(
        private val f: DynamicsInCategoriesReportViewBarFragment
    ) : ValueFormatter() {
        override fun getFormattedValue(value: Float): String {
            val index = value.toInt()
            return if (f::reportList.isInitialized && index >= 0 && index < f.reportList.size)
                f.reportList[index].Title
            else ""
        }
    }
}
