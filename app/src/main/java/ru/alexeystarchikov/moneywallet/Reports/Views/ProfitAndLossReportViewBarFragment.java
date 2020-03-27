package ru.alexeystarchikov.moneywallet.Reports.Views;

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
import ru.alexeystarchikov.moneywallet.Reports.ReportBarView;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class ProfitAndLossReportViewBarFragment extends ReportViewFragmentBase implements ReportBarView {
    private static final int LOSS_COLOR = Color.argb(0xCF, 0xFF, 0, 0);
    private static final int PROFIT_COLOR = Color.argb(0xCF, 0,0x80,0);
    private static final int DIFF_ALPHA = 0xCF;
    private static final int DIFF_COLOR = Color.argb(DIFF_ALPHA, 0,0,0xFF);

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

        viewModel.chartItems().observe(getViewLifecycleOwner(), list -> {
            chart.clear();
            Currency currency = viewModel.reportCurrency();
            if (list != null && !list.isEmpty()) {
                CombinedData data = new CombinedData();

                List<BarEntry> plEntries = new ArrayList<>();
                List<Entry> dEntries = new ArrayList<>();
                for (ChartItem item : list) {
                    ProfitAndLossChartItem plItem = (ProfitAndLossChartItem) item;
                    plEntries.add(new BarEntry(plItem.Date.getTime(), new float[]{plItem.Loss.floatValue(), plItem.Profit.floatValue()}));
                    dEntries.add(new Entry(plItem.Date.getTime(), plItem.Value.floatValue()));
                }

                //Profit & Loss
                BarDataSet set = new BarDataSet(plEntries, "Profit & Loss");
                set.setColors(LOSS_COLOR, PROFIT_COLOR);

                BarData barData = new BarData(set);

//                long l = list.get(1).Date.getTime() - list.get(0).Date.getTime();
                float f = 24 * 60 * 60 * 1000f;
                switch (viewModel.getFrequency()) {
                    case Week:
                        f *= 7;
                        break;
                    case Month:
                        f *= 30;
                        break;
                    case Year:
                        f *= 365;
                        break;
                }
                barData.setBarWidth(0.9f * f);
                data.setData(barData);

                // Diff
                LineDataSet dSet = new LineDataSet(dEntries, "Diff");
//                dSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
                dSet.setColor(DIFF_COLOR);
                dSet.setFillColor(DIFF_COLOR);
                dSet.setFillAlpha(DIFF_ALPHA);
                dSet.setDrawFilled(true);
                dSet.setFillFormatter((ds, dp) -> 0);
                LineData lineData = new LineData(dSet);
                if (getContext() != null) {
                    lineData.setValueTextColor(getTextColor(getContext()));
                }
                data.setData(lineData);

                data.setValueFormatter((value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value)));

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
