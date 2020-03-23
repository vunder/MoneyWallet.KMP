package ru.alexeystarchikov.moneywallet.Reports.Views;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class ReportViewPieFragment extends ReportViewFragmentBase {
    private Unbinder unbinder;

    @BindView(R.id.pie_chart)
    PieChart mPieChart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_report_view_pie, container, false);
        unbinder = ButterKnife.bind(this, view);

        setupPieChart();

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.chartItems().observe(getViewLifecycleOwner(), list -> {
            mPieChart.clear();
            if (list != null && !list.isEmpty()) {
                Currency currency = viewModel.reportCurrency();
                List<PieEntry> entries = new ArrayList<>();
                for (ChartItem item : list) {
                    entries.add(new PieEntry(item.Value.abs().floatValue(), item.Title));
                }

                PieDataSet dataSet = new PieDataSet(entries, "");

                ArrayList<Integer> colors = new ArrayList<>();
                for (int c : ColorTemplate.COLORFUL_COLORS) {
                    colors.add(c);
                }
                colors.add(ColorTemplate.getHoloBlue());
                for (int c : ColorTemplate.JOYFUL_COLORS) {
                    colors.add(c);
                }
                for (int c : ColorTemplate.PASTEL_COLORS) {
                    colors.add(c);
                }
                for (int c : ColorTemplate.VORDIPLOM_COLORS) {
                    colors.add(c);
                }
                for (int c : ColorTemplate.LIBERTY_COLORS) {
                    colors.add(c);
                }
                dataSet.setColors(colors);

                PieData pieData = new PieData(dataSet);
                pieData.setValueFormatter((value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value)));
                if (getContext() != null) {
                    pieData.setValueTextColor(getTextColor(getContext()));
                }
                mPieChart.setData(pieData);
                mPieChart.highlightValues(null);
                mPieChart.invalidate();
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupPieChart() {
        mPieChart.getDescription().setEnabled(false);
        mPieChart.animateY(500);
        mPieChart.setHoleRadius(0);
        mPieChart.setTransparentCircleRadius(0);
        mPieChart.setUsePercentValues(false);

        Legend legend = mPieChart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);
        legend.setTextColor(getTextColor(getContext()));
    }
}
