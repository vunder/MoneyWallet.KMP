package ru.alexeystarchikov.moneywallet.Reports.views

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewBarBinding

class ReportViewBarFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewBarBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewBarBinding.inflate(inflater, container, false)
        setupBarChart()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            viewModel.chartItems().collect { list ->
                binding.barChart.clear()
                if (list.isNotEmpty()) {
                    val entries = list.mapIndexed { index, item ->
                        BarEntry(
                            index.toFloat(),
                            item.Value.toFloat(),
                            item.Title
                        )
                    }
                    val set = BarDataSet(entries, "Tags")
                    set.setColors(*ColorTemplate.COLORFUL_COLORS)
                    val data = BarData(set)
                    data.barWidth = 0.9f
                    binding.barChart.xAxis.labelCount = list.size
                    binding.barChart.data = data
                    binding.barChart.setFitBars(true)
                    binding.barChart.invalidate()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupBarChart() {
        binding.barChart.axisRight.isEnabled = false
        binding.barChart.axisLeft.valueFormatter = LargeValueFormatter()
//        binding.barChart.xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
//            if (binding.barChart.barData.entryCount > 0) {
//                val index = value.toInt()
//                binding.barChart.barData.getDataSetByIndex(0).getEntryForIndex(index).data as String
//            } else
//                ""
//        }
        binding.barChart.xAxis.valueFormatter = BarDataValueFormatter(binding.barChart)
        binding.barChart.legend.isEnabled = false
        binding.barChart.description.isEnabled = false
        binding.barChart.animateX(500)
        binding.barChart.axisLeft.textColor = getTextColor()
        binding.barChart.xAxis.textColor = getTextColor()
    }

    class BarDataValueFormatter(
        private val chart: BarChart
    ) : ValueFormatter() {
        override fun getFormattedValue(value: Float): String =
            if (chart.barData.entryCount > 0) {
                val index = value.toInt()
                val dataset = chart.barData.getDataSetByIndex(0)
                if (index < dataset.entryCount - 1)
                    dataset.getEntryForIndex(index).data as String
                else
                    ""
            } else
                ""
    }
}
