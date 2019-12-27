package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.RadioGroup;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import ru.alexeystarchikov.moneywallet.R;

public class SchedulePostponeDialogFragment extends DialogFragment {

    private static final String ARG_DATE = SchedulePostponeDialogFragment.class.getSimpleName() + ".DATE";

    public static SchedulePostponeDialogFragment newInstance(Date date) {
        SchedulePostponeDialogFragment fragment = new SchedulePostponeDialogFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_DATE, date);
        fragment.setArguments(args);
        return fragment;
    }

    public interface SchedulePostponeDialogListener {
        void onPostpone(Date date);
    }

    private SchedulePostponeDialogListener mListener;

    public void setListener(SchedulePostponeDialogListener listener) {
        mListener = listener;
    }

    private void raisePostpone(Date date) {
        if (mListener != null) {
            mListener.onPostpone(date);
        }
    }

    private AlertDialog mDialog;

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_schedule_postpone, null);

        if (getContext() != null) {
            mDialog = new AlertDialog.Builder(getContext())
                    .setTitle(R.string.schedule_postpone_title)
                    .setCancelable(true)
                    .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                        RadioGroup radioGroup = view.findViewById(R.id.postpone_dialog_radioGroup);
                        int id = radioGroup.getCheckedRadioButtonId();
                        if (id > 0) {
                            raisePostpone(mResultDate);
                            dialogInterface.dismiss();
                        }
                    })
                    .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> dialogInterface.dismiss())
                    .setView(view)
                    .create();

            mDialog.setOnShowListener(dialogInterface -> {
                Button button = mDialog.getButton(AlertDialog.BUTTON_POSITIVE);
                button.setEnabled(false);
                CalendarView calendarView = view.findViewById(R.id.postpone_dialog_calendarView);
                calendarView.setEnabled(false);
            });
        }
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return mDialog;
    }

    private Date mDate;
    private Date mResultDate;

    private void setupDialog(View dialogView, Bundle bundle) {
        if (bundle != null && bundle.containsKey(ARG_DATE)) {
            mDate = (Date) bundle.getSerializable(ARG_DATE);
        } else {
            mDate = Calendar.getInstance(Locale.getDefault()).getTime();
        }
        RadioGroup radioGroup = dialogView.findViewById(R.id.postpone_dialog_radioGroup);
        radioGroup.clearCheck();
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (mDialog != null) {
                Button button = mDialog.getButton(AlertDialog.BUTTON_POSITIVE);
                if (button != null) {
                    button.setEnabled(true);
                }
            }
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            calendar.setTime(mDate);
            CalendarView calendarView = dialogView.findViewById(R.id.postpone_dialog_calendarView);
            if (group.getCheckedRadioButtonId() == R.id.postpone_dialog_custom) {
                calendarView.setEnabled(true);
                calendar.setTime(new Date(calendarView.getDate()));
            } else {
                calendarView.setEnabled(false);
                switch (group.getCheckedRadioButtonId()) {
                    case R.id.postpone_dialog_one_day:
                        calendar.add(Calendar.DATE, 1);
                        break;
                    case R.id.postpone_dialog_three_days:
                        calendar.add(Calendar.DATE, 3);
                        break;
                    case R.id.postpone_dialog_week:
                        calendar.add(Calendar.DATE, 7);
                        break;
                }
            }
            mResultDate = calendar.getTime();
        });
        CalendarView calendarView = dialogView.findViewById(R.id.postpone_dialog_calendarView);
        calendarView.setMinDate(Calendar.getInstance(Locale.getDefault()).getTimeInMillis());
        calendarView.setDate(mDate.getTime());
        calendarView.setEnabled(false);
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            if (radioGroup.getCheckedRadioButtonId() == R.id.postpone_dialog_custom) {
                Calendar calendar = Calendar.getInstance(Locale.getDefault());
                calendar.set(year, month, dayOfMonth);
                mResultDate = calendar.getTime();
            }
        });
    }

}
