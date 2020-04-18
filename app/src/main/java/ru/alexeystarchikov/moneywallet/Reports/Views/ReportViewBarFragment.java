package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.LargeValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class ReportViewBarFragment extends ReportViewFragmentBase {
    private Unbinder unbinder;

    @BindView(R.id.bar_chart)
    BarChart barChart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_bar, container, false);
        unbinder = ButterKnife.bind(this, view);

        setupBarChart();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.chartItems().observe(getViewLifecycleOwner(), list -> {
            barChart.clear();
            if (list != null && !list.isEmpty()) {
                List<BarEntry> entries = new ArrayList<>();
                int index = 0;
                for (ChartItem item : list) {
                    entries.add(new BarEntry(index++, item.Value.floatValue(), item.Title));
                }

                BarDataSet set = new BarDataSet(entries, "Tags");
                set.setColors(ColorTemplate.COLORFUL_COLORS);

                BarData data = new BarData(set);
                data.setBarWidth(0.9f);

                barChart.getXAxis().setLabelCount(list.size());
                barChart.setData(data);
                barChart.setFitBars(true);
                barChart.invalidate();
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupBarChart() {
        barChart.getAxisRight().setEnabled(false);
        barChart.getAxisLeft().setValueFormatter(new LargeValueFormatter());
        barChart.getXAxis().setValueFormatter((value, axis) -> {
            int index = (int) value;
            return (String) barChart.getBarData().getDataSetByIndex(0).getEntryForIndex(index).getData();
        });

        barChart.getLegend().setEnabled(false);
        barChart.getDescription().setEnabled(false);
        barChart.animateX(500);
        if (getContext() != null) {
            barChart.getAxisLeft().setTextColor(getTextColor(getContext()));
            barChart.getXAxis().setTextColor(getTextColor(getContext()));
        }
    }
}
