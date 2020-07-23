package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.NumberPicker;

import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.Locale;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import ru.alexeystarchikov.moneywallet.models.BudgetType;
import ru.alexeystarchikov.moneywallet.models.BudgetTypeTypeConverter;
import ru.alexeystarchikov.moneywallet.R;

public class BudgetDateRangeDialogFragment extends DialogFragment {

    private static final String ARG_BUDGET_TYPE = BudgetDateRangeDialogFragment.class.getName() + ".BUDGET_TYPE";
    private static final String ARG_BUDGET_RANGE_START = BudgetDateRangeDialogFragment.class.getName() + ".BUDGET_RANGE_START";
    private static final String ARG_BUDGET_RANGE_END = BudgetDateRangeDialogFragment.class.getName() + ".BUDGET_RANGE_END";

    public static BudgetDateRangeDialogFragment newInstance(BudgetType budgetType, Integer dateStart, Integer dateEnd) {
        if (dateStart == null || dateEnd == null) {
            dateStart = 1;
            if (budgetType == BudgetType.Weekly) {
                dateEnd = 7;
            } else if (budgetType == BudgetType.Monthly) {
                dateEnd = 31;
            } else {//if (budgetType == BudgetType.Yearly) {
                dateEnd = 12;
            }
        } else {
            if (budgetType == BudgetType.Weekly) {
                dateStart = Math.min(Math.max(1, dateStart), 7);
                dateEnd = Math.min(Math.max(1, dateEnd), 7);
            } else if (budgetType == BudgetType.Monthly) {
                dateStart = Math.min(Math.max(1, dateStart), 31);
                dateEnd = Math.min(Math.max(1, dateEnd), 31);
            } else {//if (budgetType == BudgetType.Yearly) {
                dateStart = Math.min(Math.max(1, dateStart), 12);
                dateEnd = Math.min(Math.max(1, dateEnd), 12);
            }
        }
        BudgetDateRangeDialogFragment fragment = new BudgetDateRangeDialogFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_BUDGET_TYPE, BudgetTypeTypeConverter.toInt(budgetType));
        args.putInt(ARG_BUDGET_RANGE_START, dateStart);
        args.putInt(ARG_BUDGET_RANGE_END, dateEnd);
        fragment.setArguments(args);
        return fragment;
    }

    public BudgetDateRangeDialogFragment() {
    }

    public interface BudgetDateRangeDialogListener {
        void onSelected(int dateStart, int dateEnd);
    }

    private BudgetType mType;
    private int mDateStart;
    private int mDateEnd;
    private BudgetDateRangeDialogListener mListener;

    public void setOnSelectListener(BudgetDateRangeDialogListener listener) {
        mListener = listener;
    }

    private void raiseSelection(int dateStart, int dateEnd) {
        if (mListener != null) {
            mListener.onSelected(dateStart, dateEnd);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_budget_date_range, null);

        if (getArguments() != null) {
            mType = BudgetTypeTypeConverter.toEnum(getArguments().getInt(ARG_BUDGET_TYPE));
            mDateStart = getArguments().getInt(ARG_BUDGET_RANGE_START);
            mDateEnd = getArguments().getInt(ARG_BUDGET_RANGE_END);
        }
        if (savedInstanceState != null) {
            mType = BudgetTypeTypeConverter.toEnum(savedInstanceState.getInt(ARG_BUDGET_TYPE));
            mDateStart = savedInstanceState.getInt(ARG_BUDGET_RANGE_START);
            mDateEnd = savedInstanceState.getInt(ARG_BUDGET_RANGE_END);
        }
        setupDialog(view);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, i) -> {
                    raiseSelection(mDateStart, mDateEnd);
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, i) -> dialogInterface.cancel())
                .create();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(ARG_BUDGET_TYPE, BudgetTypeTypeConverter.toInt(mType));
        outState.putInt(ARG_BUDGET_RANGE_START, mDateStart);
        outState.putInt(ARG_BUDGET_RANGE_END, mDateEnd);
    }

    private void setupDialog(View dialogView) {
        NumberPicker startNumberPicker = dialogView.findViewById(R.id.date_start);
        NumberPicker endNumberPicker = dialogView.findViewById(R.id.date_end);
        startNumberPicker.setMinValue(0);
        endNumberPicker.setMinValue(0);
        DateFormatSymbols dfs = DateFormatSymbols.getInstance(Locale.getDefault());
        if (mType == BudgetType.Weekly) {
            String[] names = new String[7];
            int dow = Calendar.getInstance(Locale.getDefault()).getFirstDayOfWeek();
            for (int i = 0; i < 7; ++i, ++dow) {
                names[i] = dfs.getWeekdays()[((dow - 1) % 7) + 1];
            }
            startNumberPicker.setMaxValue(6);
            startNumberPicker.setDisplayedValues(names);
            endNumberPicker.setMaxValue(6);
            endNumberPicker.setDisplayedValues(names);
        } else if (mType == BudgetType.Monthly) {
            String[] names = new String[31];
            for (int i = 0; i < 31; ++i) {
                names[i] = Integer.toString(i + 1);
            }
            startNumberPicker.setMaxValue(30);
            startNumberPicker.setDisplayedValues(names);
            endNumberPicker.setMaxValue(30);
            endNumberPicker.setDisplayedValues(names);
        } else {//if (mType == BudgetType.Yearly) {
            startNumberPicker.setMaxValue(11);
            startNumberPicker.setDisplayedValues(dfs.getMonths());
            endNumberPicker.setMaxValue(11);
            endNumberPicker.setDisplayedValues(dfs.getMonths());
        }
        startNumberPicker.setValue(mDateStart - 1);
        startNumberPicker.setOnValueChangedListener((numberPicker, oldVal, newVal) -> mDateStart = newVal + 1);
        endNumberPicker.setValue(mDateEnd - 1);
        endNumberPicker.setOnValueChangedListener((numberPicker, oldVal, newVal) -> mDateEnd = newVal + 1);
    }

}
