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
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public class ReportViewLineFragment extends ReportViewFragmentBase implements ReportLineView {
    private Unbinder unbinder;

    @BindView(R.id.line_chart)
    LineChart mLineChart;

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
                mLineChart.setData(lineData);
//                if (list.size() > 0) {
//                    mLineChart.groupBars(list.get(0).Date.getTime(), groupSpace, barSpace); // perform the "explicit" grouping
//                    mLineChart.getXAxis().setAxisMinimum(list.get(0).Date.getTime());
//                    mLineChart.getXAxis().setAxisMaximum(list.get(list.size() - 1).Date.getTime() + 1);
//                }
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
//        mLineChart.getAxisLeft().setValueFormatter((value, axis) -> currency.amountToText(BigDecimal.valueOf(value)));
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
        mLineChart.getLegend().setEnabled(false);
        mLineChart.getDescription().setEnabled(false);
        mLineChart.animateX(500);
        if (getContext() != null) {
            mLineChart.getAxisLeft().setTextColor(getTextColor(getContext()));
            mLineChart.getXAxis().setTextColor(getTextColor(getContext()));
        }
    }
}
