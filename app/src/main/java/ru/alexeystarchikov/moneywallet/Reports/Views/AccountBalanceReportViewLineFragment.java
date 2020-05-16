package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.LargeValueFormatter;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.AccountChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class AccountBalanceReportViewLineFragment extends ReportViewFragmentBase implements ReportLineView {
    @BindView(R.id.line_chart)
    LineChart mLineChart;

    private Unbinder unbinder;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_line, container, false);
        unbinder = ButterKnife.bind(this, view);

        setupLineChart();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.chartItems().observe(getViewLifecycleOwner(), list -> {
            mLineChart.clear();
            Currency currency = viewModel.reportCurrency();
            if (list != null && !list.isEmpty()) {
                LineData lineData = new LineData();
                for (ChartItem item : list) {
                    AccountChartItem accountChartItem = (AccountChartItem) item;
                    if (accountChartItem.Data.isEmpty())
                        continue;
                    List<Entry> accountEntries = new ArrayList<>();
                    for (ChartItem i : accountChartItem.Data) {
                        accountEntries.add(new Entry(i.Date.getTime(), i.Value.floatValue()));
                    }
                    LineDataSet accountDataSet = new LineDataSet(accountEntries, accountChartItem.Title);
                    lineData.addDataSet(accountDataSet);
                }

//                lineData.
                lineData.setValueFormatter((value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value)));
                if (getContext() != null) {
                    lineData.setValueTextColor(getTextColor(getContext()));
                }
                mLineChart.setData(lineData);
                mLineChart.invalidate();
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupLineChart() {
        mLineChart.getAxisRight().setEnabled(false);
        mLineChart.getAxisLeft().setValueFormatter(new LargeValueFormatter());

        DateFormat dateFormat = null;
        switch (viewModel.getFrequency()) {
            case Day:
            case Week:
                dateFormat = DateFormat.getDateInstance(DateFormat.SHORT);
                break;
            case Month:
                dateFormat = new SimpleDateFormat("MMM yy", Locale.getDefault());
                break;
            case Year:
                dateFormat = new SimpleDateFormat("yyyy", Locale.getDefault());
                break;
        }
        final DateFormat finalDateFormat = dateFormat;
        mLineChart.getXAxis().setValueFormatter((value, axis) -> finalDateFormat.format(value));
        mLineChart.getLegend().setEnabled(true);
        mLineChart.getDescription().setEnabled(false);
        mLineChart.animateX(500);
        if (getContext() != null) {
            mLineChart.getAxisLeft().setTextColor(getTextColor(getContext()));
            mLineChart.getXAxis().setTextColor(getTextColor(getContext()));
        }
    }
}
