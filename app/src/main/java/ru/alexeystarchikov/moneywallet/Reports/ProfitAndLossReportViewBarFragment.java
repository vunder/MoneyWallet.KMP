package ru.alexeystarchikov.moneywallet.Reports;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.mikephil.charting.charts.CombinedChart;
import com.github.mikephil.charting.data.CombinedData;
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
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class ProfitAndLossReportViewBarFragment extends ReportViewFragmentBase implements ReportBarView {
    private Unbinder unbinder;

    @BindView(R.id.chart)
    CombinedChart chart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_bar_profit_and_loss, container, false);
        unbinder = ButterKnife.bind(this, view);

        setupChart();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.data().observe(getViewLifecycleOwner(), list -> {
            chart.clear();
            Currency currency = viewModel.reportCurrency();
            if (list != null && !list.isEmpty()) {
                CombinedData data = new CombinedData();

                List<Entry> entries = new ArrayList<>();
                for (ChartItem item : list) {
                    entries.add(new Entry(item.Date.getTime(), item.Value.floatValue()));
                }

//                float groupSpace = 0.06f;
//                float barSpace = 0.02f; // x2 dataset
//                float barWidth = 0.45f; // x2 dataset
                // (0.02 + 0.45) * 2 + 0.06 = 1.00 -> interval per "group"
                LineDataSet lineDataSet = new LineDataSet(entries, viewModel.reportTitle().getValue());
                lineDataSet.setColor(Color.rgb(107, 212, 224));
                LineData lineData = new LineData(lineDataSet);
                lineData.setValueFormatter((value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value)));
                if (getContext() != null) {
                    lineData.setValueTextColor(getTextColor(getContext()));
                }
                //barData.setBarWidth(barWidth); // set the width of each bar
                data.setData(lineData);
//                if (list.size() > 0) {
//                    mLineChart.groupBars(list.get(0).Date.getTime(), groupSpace, barSpace); // perform the "explicit" grouping
//                    mLineChart.getXAxis().setAxisMinimum(list.get(0).Date.getTime());
//                    mLineChart.getXAxis().setAxisMaximum(list.get(list.size() - 1).Date.getTime() + 1);
//                }
                chart.setData(data);
                chart.invalidate();
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupChart() {
        // draw bars behind lines
        chart.setDrawOrder(new CombinedChart.DrawOrder[]{
                CombinedChart.DrawOrder.BAR, CombinedChart.DrawOrder.LINE
        });

        chart.getAxisRight().setEnabled(false);
//        chart.getAxisLeft().setValueFormatter((value, axis) -> currency.amountToText(BigDecimal.valueOf(value)));
        chart.getAxisLeft().setValueFormatter(new LargeValueFormatter());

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
        chart.getXAxis().setValueFormatter((value, axis) -> finalDateFormat.format(value));
        chart.getLegend().setEnabled(false);
        chart.getDescription().setEnabled(false);
        chart.animateX(500);
        if (getContext() != null) {
            chart.getAxisLeft().setTextColor(getTextColor(getContext()));
            chart.getXAxis().setTextColor(getTextColor(getContext()));
        }
    }
}
