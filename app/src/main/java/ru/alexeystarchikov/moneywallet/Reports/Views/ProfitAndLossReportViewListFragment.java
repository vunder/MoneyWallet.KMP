package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
//import android.view.ViewGroup.TableLayout.LayoutParams;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ProfitAndLossChartItem;

public class ProfitAndLossReportViewListFragment extends ReportViewFragmentBase {
    @BindView(R.id.table)
    TableLayout tableLayout;

    private Unbinder unbinder;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_list_profit_loss, container, false);
        unbinder = ButterKnife.bind(this, view);

        setupListView();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.chartItems().observe(getViewLifecycleOwner(), items -> {
            tableLayout.removeAllViews();
            TableRow headerRow = new TableRow(getContext());
            headerRow.setLayoutParams(new TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, TableLayout.LayoutParams.WRAP_CONTENT));
            TextView tv = new TextView(getContext());
            tv.setText(R.string.report_settings_dates);
            tv.setTextSize(16);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            headerRow.addView(tv, 0);
            tv = new TextView(getContext());
            tv.setText(R.string.review_incomes);
            tv.setTextSize(16);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            headerRow.addView(tv, 1);
            tv = new TextView(getContext());
            tv.setText(R.string.review_expenses);
            tv.setTextSize(16);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            headerRow.addView(tv, 2);
            tv = new TextView(getContext());
            tv.setText(R.string.report_profit_and_loss_difference);
            tv.setTextSize(16);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            headerRow.addView(tv, 3);
            tableLayout.addView(headerRow, 0);
            int row = 1;
            BigDecimal totalProfit = BigDecimal.ZERO;
            BigDecimal totalLoss = BigDecimal.ZERO;
            BigDecimal totalDiff = BigDecimal.ZERO;
            for (ChartItem item : items) {
                ProfitAndLossChartItem plItem = (ProfitAndLossChartItem) item;
                TableRow tableRow = new TableRow(getContext());
                tableRow.setLayoutParams(new TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, TableLayout.LayoutParams.WRAP_CONTENT));
                tv = new TextView(getContext());
                tv.setText(plItem.Title);
                tableRow.addView(tv, 0);
                tv = new TextView(getContext());
                tv.setText(plItem.ProfitText);
                tableRow.addView(tv, 1);
                tv = new TextView(getContext());
                tv.setText(plItem.LossText);
                tableRow.addView(tv, 2);
                tv = new TextView(getContext());
                tv.setText(plItem.ValueText);
                tableRow.addView(tv, 3);
                tableLayout.addView(tableRow, row++);
                totalProfit = totalProfit.add(plItem.Profit);
                totalLoss = totalLoss.add(plItem.Loss);
                totalDiff = totalDiff.add(plItem.Value);
            }
            TableRow sumRow = new TableRow(getContext());
            TableLayout.LayoutParams lp = new TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, TableLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, (int)(50 / getResources().getDisplayMetrics().density));
            sumRow.setLayoutParams(lp);
            Currency currency = viewModel.reportCurrency();
            tv = new TextView(getContext());
            tv.setText(R.string.total);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            sumRow.addView(tv, 0);
            tv = new TextView(getContext());
            tv.setText(currency.amountToText(totalProfit));
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            sumRow.addView(tv, 1);
            tv = new TextView(getContext());
            tv.setText(currency.amountToText(totalLoss));
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            sumRow.addView(tv, 2);
            tv = new TextView(getContext());
            tv.setText(currency.amountToText(totalDiff));
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            sumRow.addView(tv, 3);
            tableLayout.addView(sumRow, row);
            tableLayout.invalidate();
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupListView() {
//        mListView.setLayoutManager(new LinearLayoutManager(getContext()));
//        ReportViewListFragment.ReportListAdapter adapter = new ReportViewListFragment.ReportListAdapter();
//        mListView.setAdapter(adapter);
    }
}
