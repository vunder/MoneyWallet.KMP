package ru.alexeystarchikov.moneywallet.Reports.Views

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
import com.github.mikephil.charting.utils.ColorTemplate
import com.github.mikephil.charting.utils.ViewPortHandler
import ru.alexeystarchikov.moneywallet.Reports.Models.AccountChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewLineBinding
import java.math.BigDecimal
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.*

class AccountBalanceReportViewLineFragment : ReportViewFragmentBase(), ReportLineView {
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
                val lineData = LineData()
                val colors = ColorTemplate.JOYFUL_COLORS
                for (i in list.indices) {
                    val accountChartItem = list[i] as AccountChartItem
                    if (accountChartItem.Data.isEmpty()) continue
                    val accountEntries: MutableList<Entry> = ArrayList()
                    for (item in accountChartItem.Data) {
                        accountEntries.add(Entry(item.Date.time.toFloat(), item.Value.toFloat()))
                    }
                    val accountDataSet = LineDataSet(accountEntries, accountChartItem.Title)
                    accountDataSet.color = colors[i % colors.size]
                    accountDataSet.setCircleColor(colors[i % colors.size])
                    lineData.addDataSet(accountDataSet)
                }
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
        binding.lineChart.legend.isEnabled = true
        binding.lineChart.description.isEnabled = false
        binding.lineChart.animateX(500)
        if (context != null) {
            binding.lineChart.axisLeft.textColor = getTextColor(context)
            binding.lineChart.xAxis.textColor = getTextColor(context)
        }
    }
}
