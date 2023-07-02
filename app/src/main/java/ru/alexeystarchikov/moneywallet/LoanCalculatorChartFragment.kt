package ru.alexeystarchikov.moneywallet

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.viewModels.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentLoanCalculatorChartBinding
import java.util.*

@AndroidEntryPoint
class LoanCalculatorChartFragment : FragmentBase() {
    private val viewModel: LoanCalculatorViewModel by activityViewModels()
    private var _binding: FragmentLoanCalculatorChartBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoanCalculatorChartBinding.inflate(inflater, container, false)

        binding.chart.legend.isEnabled = false
        binding.chart.description.isEnabled = false
        binding.chart.xAxis.textColor = getTextColor()
        binding.chart.axisLeft.textColor = getTextColor()

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.chartData.filterNotNull().collect { list ->
                    val entries1: MutableList<BarEntry> = ArrayList()
                    val entries2: MutableList<BarEntry> = ArrayList()
                    for (item in list) {
                        entries1.add(BarEntry(item.Period.toFloat(), item.AmountLeft.toFloat()))
                        entries2.add(BarEntry(item.Period.toFloat(), item.Amount.toFloat()))
                    }
                    val groupSpace = 0.06f
                    val barSpace = 0.02f // x2 dataset
                    val barWidth = 0.45f // x2 dataset
                    // (0.02 + 0.45) * 2 + 0.06 = 1.00 -> interval per "group"
                    val barDataSet1 = BarDataSet(entries1, "Amount left")
                    barDataSet1.color = Color.rgb(107, 212, 224)
                    val barDataSet2 = BarDataSet(entries2, "Total payments")
                    barDataSet2.color = Color.rgb(18, 143, 181)
                    val barData = BarData(barDataSet1, barDataSet2)
                    barData.barWidth = barWidth // set the width of each bar
                    barData.setValueTextColor(getTextColor())
                    binding.chart.data = barData
                    if (list.isNotEmpty()) {
                        if (barData.dataSets.size > 1)
                            binding.chart.groupBars(
                                list[0].Period.toFloat(),
                                groupSpace,
                                barSpace
                            ) // perform the "explicit" grouping
                        binding.chart.xAxis.axisMinimum = list[0].Period.toFloat()
                        binding.chart.xAxis.axisMaximum = list[list.size - 1].Period + 1.toFloat()
                        binding.chart.animateXY(300, 300)
                    }
                    binding.chart.invalidate()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun getTextColor(): Int {
        val currentNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        return ContextCompat.getColor(
            requireContext(),
            if (currentNightMode == Configuration.UI_MODE_NIGHT_YES)
                android.R.color.primary_text_dark
            else
                android.R.color.primary_text_light
        )
    }
}
