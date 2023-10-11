package ru.alexeystarchikov.moneywallet.Reports.views

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewListProfitLossBinding
import ru.alexeystarchikov.moneywallet.helpers.getPixels
import java.math.BigDecimal

class ProfitAndLossReportViewListFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewListProfitLossBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportViewListProfitLossBinding.inflate(inflater, container, false)
        setupListView()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            combine(
                viewModel.chartItems(),
                viewModel.reportCurrency()
            ) { items, currency ->
                _binding?.table?.removeAllViews()
                val headerRow = TableRow(context)
                headerRow.layoutParams = TableLayout.LayoutParams(
                    TableLayout.LayoutParams.MATCH_PARENT,
                    TableLayout.LayoutParams.WRAP_CONTENT
                )
                var tv = TextView(context)
                tv.setText(R.string.report_settings_dates)
                tv.textSize = 16f
                tv.setTypeface(null, Typeface.BOLD)
                headerRow.addView(tv, 0)
                tv = TextView(context)
                tv.setText(R.string.review_incomes)
                tv.textSize = 16f
                tv.setTypeface(null, Typeface.BOLD)
                headerRow.addView(tv, 1)
                tv = TextView(context)
                tv.setText(R.string.review_expenses)
                tv.textSize = 16f
                tv.setTypeface(null, Typeface.BOLD)
                headerRow.addView(tv, 2)
                tv = TextView(context)
                tv.setText(R.string.report_profit_and_loss_difference)
                tv.textSize = 16f
                tv.setTypeface(null, Typeface.BOLD)
                headerRow.addView(tv, 3)
                _binding?.table?.addView(headerRow, 0)
                var row = 1
                var totalProfit = BigDecimal.ZERO
                var totalLoss = BigDecimal.ZERO
                var totalDiff = BigDecimal.ZERO
                for (item in items) {
                    val plItem = item as ProfitAndLossChartItem
                    val tableRow = TableRow(context)
                    tableRow.layoutParams = TableLayout.LayoutParams(
                        TableLayout.LayoutParams.MATCH_PARENT,
                        TableLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = requireContext().getPixels(4)
                        bottomMargin = requireContext().getPixels(4)
                    }
                    tv = TextView(context)
                    tv.text = plItem.Title
                    tableRow.addView(tv, 0)
                    tv = TextView(context)
                    tv.text = plItem.profitText
                    tableRow.addView(tv, 1)
                    tv = TextView(context)
                    tv.text = plItem.lossText
                    tableRow.addView(tv, 2)
                    tv = TextView(context)
                    tv.text = plItem.ValueText
                    tableRow.addView(tv, 3)
                    tableRow.setOnClickListener { viewModel.setChartItem(item) }
                    _binding?.table?.addView(tableRow, row++)
                    totalProfit = totalProfit.add(plItem.profit)
                    totalLoss = totalLoss.add(plItem.loss)
                    totalDiff = totalDiff.add(plItem.Value)
                }
                val sumRow = TableRow(context)
                val lp = TableLayout.LayoutParams(
                    TableLayout.LayoutParams.MATCH_PARENT,
                    TableLayout.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, 0, 0, (50 / resources.displayMetrics.density).toInt())
                sumRow.layoutParams = lp
                tv = TextView(context)
                tv.setText(R.string.total)
                tv.setTypeface(null, Typeface.BOLD)
                sumRow.addView(tv, 0)
                tv = TextView(context)
                tv.text = currency.amountToText(totalProfit)
                tv.setTypeface(null, Typeface.BOLD)
                sumRow.addView(tv, 1)
                tv = TextView(context)
                tv.text = currency.amountToText(totalLoss)
                tv.setTypeface(null, Typeface.BOLD)
                sumRow.addView(tv, 2)
                tv = TextView(context)
                tv.text = currency.amountToText(totalDiff)
                tv.typeface = Typeface.DEFAULT_BOLD
                sumRow.addView(tv, 3)
                _binding?.table?.addView(sumRow, row)
                _binding?.table?.invalidate()
            }
                .filter { _binding != null }
                .collect()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupListView() {
//        mListView.setLayoutManager(new LinearLayoutManager(getContext()));
//        ReportViewListFragment.ReportListAdapter adapter = new ReportViewListFragment.ReportListAdapter();
//        mListView.setAdapter(adapter);
    }
}
