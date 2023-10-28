package ru.alexeystarchikov.moneywallet.Reports.views

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.CombinedChart.DrawOrder
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.CombinedData
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IFillFormatter
import com.github.mikephil.charting.formatter.LargeValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.dataprovider.LineDataProvider
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewBarProfitAndLossBinding
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

class ProfitAndLossReportViewBarFragment : ReportViewFragmentBase(), ReportBarView {
    private var _binding: FragmentReportViewBarProfitAndLossBinding? = null
    private val binding get() = _binding!!
    private lateinit var reportList: List<ChartItem>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewBarProfitAndLossBinding.inflate(inflater, container, false)
        setupChart()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            combine(
                viewModel.chartItems(),
                viewModel.reportCurrency()
            ) { list, currency ->
                reportList = list
                if (_binding == null)
                    return@combine
                binding.chart.clear()
                if (list.isNotEmpty()) {
                    val data = CombinedData()
                    val plEntries: MutableList<BarEntry> = ArrayList()
                    val dEntries: MutableList<Entry> = ArrayList()
                    for ((index, item) in list.withIndex()) {
                        val plItem = item as ProfitAndLossChartItem
                        plEntries.add(
                            BarEntry(
                                index.toFloat(),
                                floatArrayOf(plItem.loss.toFloat(), plItem.profit.toFloat()),
                                plItem.Date
                            )
                        )
                        dEntries.add(Entry(index.toFloat(), plItem.Value.toFloat()))
                    }

                    //Profit & Loss
                    val set = BarDataSet(plEntries, "Profit & Loss")
                    set.setColors(LOSS_COLOR, PROFIT_COLOR)
                    val barData = BarData(set)
                    barData.barWidth = 0.9f
                    data.setData(barData)

                    // Diff
                    val dSet = LineDataSet(dEntries, "Diff")
                    //                dSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                    dSet.color = DIFF_COLOR
                    dSet.fillColor = DIFF_COLOR
                    dSet.fillAlpha = DIFF_ALPHA
                    dSet.setDrawFilled(true)
                    dSet.fillFormatter =
                        IFillFormatter { _: ILineDataSet?, _: LineDataProvider? -> 0f }
                    val lineData = LineData(dSet)
                    lineData.setValueTextColor(getTextColor())
                    data.setData(lineData)
//                data.setValueFormatter { value: Float, _: Entry?, _: Int, _: ViewPortHandler? ->
//                    currency.amountToText(
//                        BigDecimal.valueOf(value.toDouble())
//                    )
//                }
                    data.setValueFormatter(CurrencyValueFormatter(currency))
                    binding.chart.data = data
                    binding.chart.xAxis.axisMinimum = -0.5f
                    binding.chart.xAxis.axisMaximum = list.size - 0.5f
                    binding.chart.invalidate()
                }
            }.collect()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupChart() {
        // draw bars behind lines
        binding.chart.drawOrder = arrayOf(
            DrawOrder.BAR, DrawOrder.LINE
        )
        binding.chart.axisRight.isEnabled = false
        binding.chart.axisLeft.valueFormatter = LargeValueFormatter()
        val dateFormat: DateFormat? = when (viewModel.frequency) {
            ReportFrequency.Day, ReportFrequency.Week ->
                DateFormat.getDateInstance(DateFormat.SHORT)

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.FiscalYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
//        binding.chart.xAxis.valueFormatter = IAxisValueFormatter { value: Float, _: AxisBase? ->
//            val index = value.toInt()
//            if (::reportList.isInitialized && index >= 0 && index < reportList.size) dateFormat?.format(
//                reportList[index].Date
//            ) else ""
//        }
        binding.chart.xAxis.valueFormatter = XAxisFormatter(this, dateFormat)
        binding.chart.xAxis.granularity = 1f
        binding.chart.legend.isEnabled = false
        binding.chart.description.isEnabled = false
        binding.chart.animateX(500)
        binding.chart.axisLeft.textColor = getTextColor()
        binding.chart.xAxis.textColor = getTextColor()
    }

    class XAxisFormatter(
        private val f: ProfitAndLossReportViewBarFragment,
        private val dateFormat: DateFormat?
    ) : ValueFormatter() {
        override fun getFormattedValue(value: Float): String {
            val index = value.toInt()
            return if (f::reportList.isInitialized && index >= 0 && index < f.reportList.size)
                dateFormat?.format(f.reportList[index].Date) ?: ""
            else ""
        }
    }

    companion object {
        val LOSS_COLOR = Color.argb(0xCF, 0xFF, 0, 0)
        val PROFIT_COLOR = Color.argb(0xCF, 0, 0x80, 0)
        const val DIFF_ALPHA = 0xCF
        val DIFF_COLOR = Color.argb(DIFF_ALPHA, 0, 0, 0xFF)
    }
}
