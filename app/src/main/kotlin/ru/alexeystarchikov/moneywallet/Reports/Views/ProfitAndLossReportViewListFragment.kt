package ru.alexeystarchikov.moneywallet.Reports.Views

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.Models.ProfitAndLossChartItem
import ru.alexeystarchikov.moneywallet.databinding.FragmentReportViewListProfitLossBinding
import java.math.BigDecimal

class ProfitAndLossReportViewListFragment : ReportViewFragmentBase() {
    private var _binding: FragmentReportViewListProfitLossBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentReportViewListProfitLossBinding.inflate(inflater, container, false)
        setupListView()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.chartItems().observe(viewLifecycleOwner, { items: List<ChartItem> ->
            binding.table.removeAllViews()
            val headerRow = TableRow(context)
            headerRow.layoutParams = TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, TableLayout.LayoutParams.WRAP_CONTENT)
            var tv = TextView(context)
            tv.setText(R.string.report_settings_dates)
            tv.textSize = 16f
            tv.typeface = Typeface.DEFAULT_BOLD
            headerRow.addView(tv, 0)
            tv = TextView(context)
            tv.setText(R.string.review_incomes)
            tv.textSize = 16f
            tv.typeface = Typeface.DEFAULT_BOLD
            headerRow.addView(tv, 1)
            tv = TextView(context)
            tv.setText(R.string.review_expenses)
            tv.textSize = 16f
            tv.typeface = Typeface.DEFAULT_BOLD
            headerRow.addView(tv, 2)
            tv = TextView(context)
            tv.setText(R.string.report_profit_and_loss_difference)
            tv.textSize = 16f
            tv.typeface = Typeface.DEFAULT_BOLD
            headerRow.addView(tv, 3)
            binding.table.addView(headerRow, 0)
            var row = 1
            var totalProfit = BigDecimal.ZERO
            var totalLoss = BigDecimal.ZERO
            var totalDiff = BigDecimal.ZERO
            for (item in items) {
                val plItem = item as ProfitAndLossChartItem
                val tableRow = TableRow(context)
                tableRow.layoutParams = TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, TableLayout.LayoutParams.WRAP_CONTENT)
                tv = TextView(context)
                tv.text = plItem.Title
                tableRow.addView(tv, 0)
                tv = TextView(context)
                tv.text = plItem.ProfitText
                tableRow.addView(tv, 1)
                tv = TextView(context)
                tv.text = plItem.LossText
                tableRow.addView(tv, 2)
                tv = TextView(context)
                tv.text = plItem.ValueText
                tableRow.addView(tv, 3)
                binding.table.addView(tableRow, row++)
                totalProfit = totalProfit.add(plItem.Profit)
                totalLoss = totalLoss.add(plItem.Loss)
                totalDiff = totalDiff.add(plItem.Value)
            }
            val sumRow = TableRow(context)
            val lp = TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, TableLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(0, 0, 0, (50 / resources.displayMetrics.density).toInt())
            sumRow.layoutParams = lp
            val currency = viewModel.reportCurrency()
            tv = TextView(context)
            tv.setText(R.string.total)
            tv.typeface = Typeface.DEFAULT_BOLD
            sumRow.addView(tv, 0)
            tv = TextView(context)
            tv.text = currency.amountToText(totalProfit)
            tv.typeface = Typeface.DEFAULT_BOLD
            sumRow.addView(tv, 1)
            tv = TextView(context)
            tv.text = currency.amountToText(totalLoss)
            tv.typeface = Typeface.DEFAULT_BOLD
            sumRow.addView(tv, 2)
            tv = TextView(context)
            tv.text = currency.amountToText(totalDiff)
            tv.typeface = Typeface.DEFAULT_BOLD
            sumRow.addView(tv, 3)
            binding.table.addView(sumRow, row)
            binding.table.invalidate()
        })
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
