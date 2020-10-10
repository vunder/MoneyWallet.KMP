package ru.alexeystarchikov.moneywallet;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.graphics.Color;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.ViewModels.LoanCalculatorViewModel;

public class LoanCalculatorChartFragment extends Fragment {

    @Inject
    ViewModelProvider.Factory viewModelFactory;
    private LoanCalculatorViewModel viewModel;
    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);

            viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(LoanCalculatorViewModel.class);
        }
    }

    @BindView(R.id.chart)
    BarChart chart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_loan_calculator_chart, container, false);
        unbinder = ButterKnife.bind(this, view);

        chart.getLegend().setEnabled(false);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.chartData().observe(getViewLifecycleOwner(), list -> {
            if (list != null) {
                List<BarEntry> entries1 = new ArrayList<>();
                List<BarEntry> entries2 = new ArrayList<>();
                for (LoanCalculatorViewModel.LoanData item : list) {
                    entries1.add(new BarEntry(item.Period, (float) item.AmountLeft));
                    entries2.add(new BarEntry(item.Period, (float) item.Amount));
                }

                float groupSpace = 0.06f;
                float barSpace = 0.02f; // x2 dataset
                float barWidth = 0.45f; // x2 dataset
                // (0.02 + 0.45) * 2 + 0.06 = 1.00 -> interval per "group"
                BarDataSet barDataSet1 = new BarDataSet(entries1, "Amount left");
                barDataSet1.setColor(Color.rgb(107, 212, 224));
                BarDataSet barDataSet2 = new BarDataSet(entries2, "Total payments");
                barDataSet2.setColor(Color.rgb(18, 143, 181));
                BarData barData = new BarData(barDataSet1, barDataSet2);
                barData.setBarWidth(barWidth); // set the width of each bar
                chart.setData(barData);
                if (list.size() > 0) {
                    if (list.size() > 2)
                        chart.groupBars(list.get(0).Period, groupSpace, barSpace); // perform the "explicit" grouping
                    chart.getXAxis().setAxisMinimum(list.get(0).Period);
                    chart.getXAxis().setAxisMaximum(list.get(list.size() - 1).Period + 1);
                }
                chart.invalidate();
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

}
