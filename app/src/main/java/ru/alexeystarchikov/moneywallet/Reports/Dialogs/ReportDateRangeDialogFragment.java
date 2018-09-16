package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ReportDateRangeDialogFragment extends DialogFragment {

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private CustomReportViewModel mViewModel;
    private ReportDateRange mDateRange;
    private ReportDateRange mLastDateRange;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        ReportsViewModel reportsViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory)
                .get(ReportsViewModel.class);
        ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
        if (presenter != null) {
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory)
                    .get(presenter.ReportType);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_reports_date_range, null, false);

        mDateRange = mViewModel.getDateRange();
        mLastDateRange = mDateRange;

        setupDialog(view, savedInstanceState);

        return new AlertDialog.Builder(getContext())
                .setTitle(R.string.report_settings_dates)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                    mViewModel.setDateRange(mDateRange);
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> dialogInterface.dismiss())
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        if (getActivity() != null) {
            Spinner typeSpinner = dialogView.findViewById(R.id.date_range_type);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getActivity(), android.R.layout.simple_list_item_1, new String[]{
                    getString(R.string.report_settings_dates_month1),
                    getString(R.string.report_settings_dates_prev_month),
                    getString(R.string.report_settings_dates_months3),
                    getString(R.string.report_settings_dates_half_year),
                    getString(R.string.report_settings_dates_year),
                    getString(R.string.report_settings_dates_custom),
                    getString(R.string.report_settings_dates_all_the_time)
            });
            typeSpinner.setAdapter(adapter);
            typeSpinner.setSelection(mDateRange.ordinal());
            typeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                    mDateRange = ReportDateRange.values()[position];
                    if (mDateRange != ReportDateRange.Custom) {
                        mLastDateRange = mDateRange;
                    }
                    updateDateInputs(dialogView);
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });

            updateDateInputs(dialogView);
        }
    }

    private void updateDateInputs(View dialogView) {
        Date[] dates = new Date[2];
        mViewModel.getConfiguration().getDateRange(dates, mLastDateRange);

        TextView startDate = dialogView.findViewById(R.id.date_range_start);
        startDate.setVisibility(mDateRange != ReportDateRange.Custom ? View.GONE : View.VISIBLE);
        startDate.setText(DateFormat.getDateInstance().format(dates[0]));

        TextView endDate = dialogView.findViewById(R.id.date_range_end);
        endDate.setVisibility(mDateRange != ReportDateRange.Custom ? View.GONE : View.VISIBLE);
        endDate.setText(DateFormat.getDateInstance().format(dates[1]));
    }

}
