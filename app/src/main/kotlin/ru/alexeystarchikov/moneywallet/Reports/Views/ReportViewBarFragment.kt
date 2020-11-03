package ru.alexeystarchikov.moneywallet.Reports.Views

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.github.mikephil.charting.components.AxisBase
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IAxisValueFormatter
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewBarBinding
import java.util.*

class ReportViewBarFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewBarBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentReportViewBarBinding.inflate(inflater, container, false)
        setupBarChart()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.chartItems().observe(viewLifecycleOwner, { list: List<ChartItem> ->
            binding.barChart.clear()
            if (list.isNotEmpty()) {
                val entries: MutableList<BarEntry> = ArrayList()
                for ((index, item) in list.withIndex()) {
                    entries.add(BarEntry(index.toFloat(), item.Value.toFloat(), item.Title))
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
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupBarChart() {
        binding.barChart.axisRight.isEnabled = false
        binding.barChart.axisLeft.valueFormatter = LargeValueFormatter()
        binding.barChart.xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
            val index = value.toInt()
            binding.barChart.barData.getDataSetByIndex(0).getEntryForIndex(index).data as String
        }
        binding.barChart.legend.isEnabled = false
        binding.barChart.description.isEnabled = false
        binding.barChart.animateX(500)
        if (context != null) {
            binding.barChart.axisLeft.textColor = getTextColor(context)
            binding.barChart.xAxis.textColor = getTextColor(context)
        }
    }
}
