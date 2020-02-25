package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;

import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.DateTimeUtils;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ReportDateRangeDialogFragment extends DialogFragment {

    public interface OnApply {
        void apply();
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private CustomReportViewModel mViewModel;
    private ReportDateRange mDateRange;
    private Date[] mDates = new Date[2];
    private OnApply mOnApply;

    public void setOnApply(OnApply listener) {
        mOnApply = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);

            ReportsViewModel reportsViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory)
                    .get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory)
                        .get(presenter.ReportType);
            }
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_reports_date_range, null, false);

        mDateRange = mViewModel.getDateRange();
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        mDates[0] = calendar.getTime();
        mDates[1] = calendar.getTime();
        mViewModel.getDates(mDates);

        setupDialog(view);

        return new AlertDialog.Builder(getContext())
                .setTitle(R.string.report_settings_dates)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                    mViewModel.setDateRange(mDateRange);
                    if (mDateRange == ReportDateRange.Custom) {
                        mViewModel.getConfiguration().setDates(mDates);
                    }
                    dialogInterface.dismiss();
                    if (mOnApply != null) {
                        mOnApply.apply();
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> dialogInterface.dismiss())
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView) {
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
                    updateDateInputs(dialogView);
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });

            setupDateInput(dialogView);
            updateDateInputs(dialogView);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupDateInput(View dialogView) {
        if (getContext() != null) {
            TextView startDate = dialogView.findViewById(R.id.date_range_start);
            startDate.setClickable(true);
            View.OnClickListener dateListener = v -> {
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(mDates[0]);
                DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                        (datePicker, year, month, dayOfMonth) -> {
                            Calendar calendar1 = Calendar.getInstance();
                            DateTimeUtils.resetTime(calendar1);
                            calendar1.set(Calendar.YEAR, year);
                            calendar1.set(Calendar.MONTH, month);
                            calendar1.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                            startDate.setText(DateFormat.getDateInstance().format(calendar1.getTime()));
                            mDates[0] = calendar1.getTime();
                        },
                        calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
                );
                datePickerDialog.show();
            };
            startDate.setOnClickListener(dateListener);
            startDate.setOnTouchListener((v, motionEvent) -> {
                final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

                final Drawable[] drawables = startDate.getCompoundDrawables();
                if (drawables.length > 0 && motionEvent.getAction() == MotionEvent.ACTION_UP) {
                    if (motionEvent.getX() <= drawables[DRAWABLE_LEFT].getBounds().width()) {
                        dateListener.onClick(startDate);
                        return true;
                    }
                }
                return false;
            });

            TextView endDate = dialogView.findViewById(R.id.date_range_end);
            endDate.setClickable(true);
            View.OnClickListener endDateListener = v -> {
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(mDates[1]);
                DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                        (datePicker, year, month, dayOfMonth) -> {
                            Calendar calendar1 = Calendar.getInstance();
                            DateTimeUtils.resetTime(calendar1);
                            calendar1.set(Calendar.YEAR, year);
                            calendar1.set(Calendar.MONTH, month);
                            calendar1.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                            endDate.setText(DateFormat.getDateInstance().format(calendar1.getTime()));
                            calendar.add(Calendar.DATE, 1);
                            calendar.add(Calendar.MILLISECOND, -1);
                            mDates[1] = calendar1.getTime();
                        },
                        calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
                );
                datePickerDialog.show();
            };
            endDate.setOnClickListener(endDateListener);
            endDate.setOnTouchListener((v, motionEvent) -> {
                final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

                final Drawable[] drawables = endDate.getCompoundDrawables();
                if (drawables.length > 0 && motionEvent.getAction() == MotionEvent.ACTION_UP) {
                    if (motionEvent.getX() <= drawables[DRAWABLE_LEFT].getBounds().width()) {
                        endDateListener.onClick(endDate);
                        return true;
                    }
                }
                return false;
            });
        }
    }

    private void updateDateInputs(View dialogView) {
        if (mDates[0] == null || mDates[1] == null) {
            return;
        }

        boolean visible = mDateRange == ReportDateRange.Custom;

        TextView startDate = dialogView.findViewById(R.id.date_range_start);
        startDate.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            startDate.setText(DateFormat.getDateInstance().format(mDates[0]));
        }

        TextView endDate = dialogView.findViewById(R.id.date_range_end);
        endDate.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            calendar.setTime(mDates[1]);
            DateTimeUtils.resetTime(calendar);
            calendar.add(Calendar.DATE, -1);
            endDate.setText(DateFormat.getDateInstance().format(calendar.getTime()));
        }
    }

}
