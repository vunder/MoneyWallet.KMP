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
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class ReportViewPieFragment extends ReportViewFragmentBase {
    private Unbinder unbinder;

    @BindView(R.id.pie_chart)
    PieChart mPieChart;
    private boolean showPercent;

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
                BigDecimal total = BigDecimal.ZERO;
                for (ChartItem item : list) {
                    total = total.add(item.Value.abs());
                }

                BigDecimal leftValue = BigDecimal.ZERO;
                List<PieEntry> entries = new ArrayList<>();
                for (ChartItem item : list) {
                    if (item.Value.abs().divide(total, MathContext.DECIMAL128).floatValue() > 0.01f)
                        entries.add(new PieEntry(item.Value.abs().floatValue(), item.Title));
                    else
                        leftValue = leftValue.add(item.Value.abs());
                }
                if (leftValue.compareTo(BigDecimal.ZERO) != 0) {
                    entries.add(new PieEntry(leftValue.floatValue(), getString(R.string.report_view_pie_other)));
                }

                PieDataSet dataSet = new PieDataSet(entries, "");

                ArrayList<Integer> colors = new ArrayList<>();
                for (int c : ColorTemplate.VORDIPLOM_COLORS)
                    colors.add(c);

                for (int c : ColorTemplate.JOYFUL_COLORS)
                    colors.add(c);

                for (int c : ColorTemplate.COLORFUL_COLORS)
                    colors.add(c);

                for (int c : ColorTemplate.LIBERTY_COLORS)
                    colors.add(c);

                for (int c : ColorTemplate.PASTEL_COLORS)
                    colors.add(c);

                colors.add(ColorTemplate.getHoloBlue());
                dataSet.setColors(colors);
                dataSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
                dataSet.setXValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);

                dataSet.setSliceSpace(3f);
                dataSet.setSelectionShift(5f);

                PieData pieData = new PieData(dataSet);
                if (getContext() != null) {
                    pieData.setValueTextColor(getTextColor(getContext()));
                }
                triggerPercents(showPercent, mPieChart, pieData, viewModel.reportCurrency());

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

    @OnCheckedChanged(R.id.show_percent)
    void showPercentChecked(boolean flag) {
        showPercent = flag;
        triggerPercents(showPercent, mPieChart, mPieChart.getData(), viewModel.reportCurrency());
        mPieChart.invalidate();
    }

    private void setupPieChart() {
        mPieChart.getDescription().setEnabled(false);
        mPieChart.animateXY(500, 500);
        mPieChart.setHoleRadius(58);
        mPieChart.setTransparentCircleRadius(61);
        mPieChart.setExtraOffsets(15, 0, 15, 0);
        mPieChart.setDrawHoleEnabled(true);
        mPieChart.setEntryLabelColor(getTextColor(getContext()));

        Legend legend = mPieChart.getLegend();
        legend.setDrawInside(false);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);
        legend.setTextColor(getTextColor(getContext()));
    }

    private void triggerPercents(boolean flag, PieChart chart, PieData data, Currency currency) {
        chart.setUsePercentValues(flag);
        if (data != null) {
            data.setValueFormatter(
                    flag
                            ? new PercentFormatter()
                            : (value, entry, dataSetIndex, viewPortHandler) -> currency.amountToText(BigDecimal.valueOf(value))
            );
        }
    }
}
