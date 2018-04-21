package ru.alexeystarchikov.moneywallet;

import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineDataSet;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.ViewModels.LoanCalculatorViewModel;

public class LoanCalculatorChartFragment extends Fragment {

    @Inject ViewModelProvider.Factory viewModelFactory;
    private LoanCalculatorViewModel viewModel;
    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        viewModel = ViewModelProviders.of(getActivity(), viewModelFactory).get(LoanCalculatorViewModel.class);
    }

    @BindView(R.id.chart) BarChart chart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_loan_calculator_chart, container, false);
        unbinder = ButterKnife.bind(this, view);

        viewModel.chartData().observe(this, list -> {
            if (list != null) {
                List<BarEntry> entries = new ArrayList<>();
                for (LoanCalculatorViewModel.LoanData item : list) {
                    entries.add(new BarEntry(item.Period, (float) item.AmountLeft));
                }
                BarDataSet dataSet = new BarDataSet(entries, "Label");
                BarData lineData = new BarData(dataSet);
                chart.setData(lineData);
                chart.invalidate();
            }
        });

        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

}
