package ru.alexeystarchikov.moneywallet.Reports;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.mikephil.charting.charts.CombinedChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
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
import ru.alexeystarchikov.moneywallet.Reports.Models.ProfitAndLossChartItem;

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

                //Profit & Loss
                List<BarEntry> pEntries = new ArrayList<>();
                List<BarEntry> lEntries = new ArrayList<>();
                for (ChartItem item : list) {
                    pEntries.add(new BarEntry(item.Date.getTime(), ((ProfitAndLossChartItem)item).Profit.floatValue()));
                    lEntries.add(new BarEntry(item.Date.getTime(), ((ProfitAndLossChartItem)item).Loss.floatValue()));
                }
                BarDataSet pSet = new BarDataSet(pEntries, "Profit");
                pSet.setColor(Color.GREEN);
                BarDataSet lSet = new BarDataSet(lEntries, "Loss");
                pSet.setColor(Color.RED);

                float groupSpace = 0.06f;
                float barSpace = 0.02f; // x2 dataset
                float barWidth = 0.45f; // x2 dataset
                // (0.45 + 0.02) * 2 + 0.06 = 1.00 -> interval per "group"
                BarData d1 = new BarData(pSet);
                BarData d2 = new BarData(lSet);
                data.setData(d1);
                data.setData(d2);
                d1.setBarWidth(barWidth);
                d2.setBarWidth(barWidth);

                // Diff
                List<Entry> dEntries = new ArrayList<>();
                for (ChartItem item : list) {
                    dEntries.add(new Entry(item.Date.getTime(), item.Value.floatValue()));
                }
                LineDataSet lineDataSet = new LineDataSet(dEntries, viewModel.reportTitle().getValue());
                lineDataSet.setColor(Color.rgb(107, 212, 224));
//                lineDataSet.setFillColor(Color.rgb(107, 212, 224));
                LineData lineData = new LineData(lineDataSet);
                lineData.setValueFormatter((value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value)));
                if (getContext() != null) {
                    lineData.setValueTextColor(getTextColor(getContext()));
                }
                data.setData(lineData);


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
