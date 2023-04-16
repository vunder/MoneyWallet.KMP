package ru.alexeystarchikov.moneywallet.Reports.views

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.models.AccountChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewLineBinding
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.*

class AccountBalanceReportViewLineFragment : ReportViewFragmentBase(), ReportLineView {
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            combine(
                viewModel.chartItems(),
                viewModel.reportCurrency()
            ) { list, currency ->
                binding.lineChart.clear()
                if (list.isNotEmpty()) {
                    val lineData = LineData()
                    val colors = ColorTemplate.JOYFUL_COLORS
                    for (i in list.indices) {
                        val accountChartItem = list[i] as AccountChartItem
                        if (accountChartItem.data.isEmpty()) continue
                        val accountEntries = accountChartItem.data.map {
                            Entry(
                                it.Date.time.toFloat(),
                                it.Value.toFloat()
                            )
                        }
                        val accountDataSet = LineDataSet(accountEntries, accountChartItem.Title)
                        accountDataSet.color = colors[i % colors.size]
                        accountDataSet.setCircleColor(colors[i % colors.size])
                        lineData.addDataSet(accountDataSet)
                    }
//                lineData.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? -> currency.amountToText(BigDecimal.valueOf(value.toDouble())) }
                    lineData.setValueFormatter(CurrencyValueFormatter(currency))
                    if (context != null) {
                        lineData.setValueTextColor(getTextColor())
                    }
                    binding.lineChart.data = lineData
                    binding.lineChart.invalidate()
                }
            }.collect()
        }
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
//        binding.lineChart.xAxis.valueFormatter =
//            IAxisValueFormatter { value: Float, _: AxisBase? -> dateFormat?.format(value) }
        binding.lineChart.xAxis.valueFormatter = DateTimeValueFormatter(dateFormat)
        binding.lineChart.legend.isEnabled = true
        binding.lineChart.description.isEnabled = false
        binding.lineChart.animateX(500)
        if (context != null) {
            binding.lineChart.axisLeft.textColor = getTextColor()
            binding.lineChart.xAxis.textColor = getTextColor()
        }
    }
}
