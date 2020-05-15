package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.MarkerView;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.formatter.LargeValueFormatter;
import com.github.mikephil.charting.utils.ViewPortHandler;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.DynamicsInCategoryChartItem;
import ru.alexeystarchikov.moneywallet.Reports.ReportBarView;

public class DynamicsInCategoriesReportViewBarFragment extends ReportViewFragmentBase implements ReportBarView {
    private Unbinder unbinder;

    @BindView(R.id.chart)
    BarChart chart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_bar_dynamics_in_categories, container, false);
        unbinder = ButterKnife.bind(this, view);

        setupChart();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.chartItems().observe(getViewLifecycleOwner(), list -> {
            chart.clear();
            if (list != null && !list.isEmpty()) {
                BarData barData = new BarData();
                int[] colors = {
                        Color.parseColor("#f44336"), Color.parseColor("#3F51B5"), Color.parseColor("#009688"),
                        Color.parseColor("#FFEB3B"), Color.parseColor("#795548"), Color.parseColor("#E91E63"),
                        Color.parseColor("#2196F3"), Color.parseColor("#4CAF50"), Color.parseColor("#FFC107"),
                        Color.parseColor("#9E9E9E"), Color.parseColor("#9C27B0"), Color.parseColor("#03A9F4"),
                        Color.parseColor("#8BC34A"), Color.parseColor("#FF9800")
                };
                for (int i = 0; i < ((DynamicsInCategoryChartItem) list.get(0)).months.size(); ++i) {
                    List<BarEntry> entries = new ArrayList<>();
                    for (ChartItem item : list) {
                        DynamicsInCategoryChartItem dcItem = (DynamicsInCategoryChartItem) item;
                        entries.add(new BarEntry(i, dcItem.months.get(i).Value.abs().floatValue() + 1, dcItem.months.get(i)));
                    }
                    BarDataSet dataSet = new BarDataSet(entries, ((DynamicsInCategoryChartItem) list.get(0)).months.get(i).Title);
                    dataSet.setColor(colors[barData.getDataSetCount() % colors.length]);
                    barData.addDataSet(dataSet);
                }

                DynamicsInCategoryChartItem di = (DynamicsInCategoryChartItem) list.get(0);
                barData.setBarWidth(0.8f / di.months.size());
                barData.setValueFormatter(new LargeValueFormatter() {
                    @Override
                    public String getFormattedValue(float value, Entry entry, int dataSetIndex, ViewPortHandler viewPortHandler) {
//                        ChartItem ci = (ChartItem) entry.getData();
//                        return super.getFormattedValue(ci.Value.floatValue(), entry, dataSetIndex, viewPortHandler);
                        return "";
                    }
                });

                chart.setData(barData);
                if (list.size() > 1) {
                    chart.groupBars(0, 0.2f, 0);
                }
                chart.getXAxis().setAxisMinimum(0);
                chart.getXAxis().setAxisMaximum(list.size());
                chart.invalidate(); // refresh
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupChart() {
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
        chart.getXAxis().setValueFormatter((value, axis) -> {
            List<? extends ChartItem> items = viewModel.getReportItems();
            int index = (int) value;
            if (index >= 0 && index < items.size())
                return items.get(index).Title;
            return "";
        });
        chart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        chart.getXAxis().setCenterAxisLabels(true);
        chart.getXAxis().setGranularity(1f);
        chart.getLegend().setEnabled(true);
        chart.getDescription().setEnabled(false);
        chart.animateX(500);

        MyMarkerView mv = new MyMarkerView(getContext(), R.layout.custom_marker_view);
        mv.setChartView(chart); // For bounds control
        chart.setMarker(mv); // Set the marker to the chart

        if (getContext() != null) {
            chart.getAxisLeft().setTextColor(getTextColor(getContext()));
            chart.getXAxis().setTextColor(getTextColor(getContext()));
        }
    }
}
