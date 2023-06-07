package ru.alexeystarchikov.moneywallet.Reports.views

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewPieBinding
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.util.*

class ReportViewPieFragment : ReportViewFragmentBase() {
    private var showPercent = false
    private var _binding: FragmentReportViewPieBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewPieBinding.inflate(inflater, container, false)
        setupPieChart()
        binding.showPercent.setOnCheckedChangeListener { _, x -> showPercentChecked(x) }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            combine(
                viewModel.chartItems(),
                viewModel.reportCurrency()
            ) { list, currency -> list to currency }
                .filter { _binding != null }
                .collect { (list, currency) ->
                    binding.pieChart.clear()
                    if (list.isNotEmpty()) {
                        var total = BigDecimal.ZERO
                        for (item in list) {
                            total = total.add(item.Value.abs())
                        }
                        var leftValue = BigDecimal.ZERO
                        val entries: MutableList<PieEntry> = ArrayList()
                        for (item in list) {
                            if (total.compareTo(BigDecimal.ZERO) != 0 && item.Value.abs()
                                    .divide(total, MathContext.DECIMAL128).toFloat() > 0.01f
                            )
                                entries.add(PieEntry(item.Value.abs().toFloat(), item.Title))
                            else
                                leftValue = leftValue.add(item.Value.abs())
                        }
                        if (leftValue.compareTo(BigDecimal.ZERO) != 0) {
                            entries.add(
                                PieEntry(
                                    leftValue.toFloat(),
                                    getString(R.string.report_view_pie_other)
                                )
                            )
                        }
                        val dataSet = PieDataSet(entries, "")
                        val colors = ColorTemplate.VORDIPLOM_COLORS +
                                ColorTemplate.JOYFUL_COLORS +
                                ColorTemplate.COLORFUL_COLORS +
                                ColorTemplate.LIBERTY_COLORS +
                                ColorTemplate.PASTEL_COLORS +
                                ColorTemplate.getHoloBlue()
                        dataSet.colors = colors.toList()
                        dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
                        dataSet.xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
                        dataSet.sliceSpace = 3f
                        dataSet.selectionShift = 5f
                        val pieData = PieData(dataSet)
                        pieData.setValueTextColor(getTextColor())
                        triggerPercents(showPercent, binding.pieChart, pieData, currency)
                        binding.pieChart.data = pieData
                        binding.pieChart.highlightValues(null)
                        binding.pieChart.invalidate()
                    }
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun showPercentChecked(flag: Boolean) {
        showPercent = flag
        lifecycleScope.launch {
            triggerPercents(
                showPercent,
                binding.pieChart,
                binding.pieChart.data,
                viewModel.reportCurrency().first()
            )
            binding.pieChart.invalidate()
        }
    }

    private fun setupPieChart() {
        binding.pieChart.description.isEnabled = false
        binding.pieChart.animateXY(500, 500)
        binding.pieChart.holeRadius = 58f
        binding.pieChart.transparentCircleRadius = 61f
        binding.pieChart.setExtraOffsets(15f, 0f, 15f, 0f)
        binding.pieChart.isDrawHoleEnabled = true
        binding.pieChart.setEntryLabelColor(getTextColor())
        val legend = binding.pieChart.legend
        legend.setDrawInside(false)
        legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
        legend.horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
        legend.orientation = Legend.LegendOrientation.VERTICAL
        legend.textColor = getTextColor()
    }

    private fun triggerPercents(
        flag: Boolean,
        chart: PieChart,
        data: PieData?,
        currency: Currency
    ) {
        chart.setUsePercentValues(flag)
        data?.setValueFormatter(
            if (flag)
                PercentFormatter()
            else
//                    IValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? -> currency.amountToText(BigDecimal.valueOf(value.toDouble())) }
                CurrencyValueFormatter(currency)
        )
    }
}
