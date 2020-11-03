package ru.alexeystarchikov.moneywallet.Reports.Views

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.github.mikephil.charting.components.AxisBase
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IAxisValueFormatter
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.utils.ViewPortHandler
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewLineBinding
import java.math.BigDecimal
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.*

class ReportViewLineFragment : ReportViewFragmentBase(), ReportLineView {
    private var _binding: FragmentReportViewLineBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentReportViewLineBinding.inflate(inflater, container, false)
        setupLineChart()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.chartItems().observe(viewLifecycleOwner, { list: List<ChartItem> ->
            binding.lineChart.clear()
            val currency = viewModel.reportCurrency()
            if (list.isNotEmpty()) {
                val entries: MutableList<Entry> = ArrayList()
                for (item in list) {
                    entries.add(Entry(item.Date.time.toFloat(), item.Value.toFloat()))
                }
                val lineDataSet = LineDataSet(entries, viewModel.reportTitle().value)
                lineDataSet.color = Color.rgb(107, 212, 224)
                val lineData = LineData(lineDataSet)
                lineData.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? -> currency.amountToText(BigDecimal.valueOf(value.toDouble())) }
                if (context != null) {
                    lineData.setValueTextColor(getTextColor(context))
                }
                binding.lineChart.data = lineData
                binding.lineChart.invalidate()
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupLineChart() {
        binding.lineChart.axisRight.isEnabled = false
        binding.lineChart.axisLeft.valueFormatter = LargeValueFormatter()
        val dateFormat: DateFormat? = when (viewModel.frequency) {
            ReportFrequency.Day, ReportFrequency.Week -> DateFormat.getDateInstance(DateFormat.SHORT)
            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year -> SimpleDateFormat("yyyy", Locale.getDefault())
        }
        binding.lineChart.xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? -> dateFormat?.format(value) }
        binding.lineChart.legend.isEnabled = false
        binding.lineChart.description.isEnabled = false
        binding.lineChart.animateX(500)
        if (context != null) {
            binding.lineChart.axisLeft.textColor = getTextColor(context)
            binding.lineChart.xAxis.textColor = getTextColor(context)
        }
    }
}
