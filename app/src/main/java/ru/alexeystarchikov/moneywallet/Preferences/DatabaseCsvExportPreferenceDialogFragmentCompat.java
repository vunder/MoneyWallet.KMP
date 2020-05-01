package ru.alexeystarchikov.moneywallet.Preferences;

import android.app.DatePickerDialog;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.preference.PreferenceDialogFragmentCompat;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.OnTouch;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;

public class DatabaseCsvExportPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {
    static DatabaseCsvExportPreferenceDialogFragmentCompat newInstance(String key) {
        final DatabaseCsvExportPreferenceDialogFragmentCompat fragment = new DatabaseCsvExportPreferenceDialogFragmentCompat();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);

        return fragment;
    }

    @Inject
    MoneyWalletDatabase database;
    @BindView(R.id.all_accounts)
    CheckBox allAccountsCheckBox;
    @BindView(R.id.account_include)
    View accountIncludeView;
    @BindView(R.id.transaction_edit_account)
    Button accountButton;
    @BindView(R.id.start_date)
    TextView startDateTextView;
    @BindView(R.id.end_date)
    TextView endDateTextView;

    private Unbinder unbinder;
    private boolean allAccounts;
    private Account account;
    private Date startDate;
    private Date endDate;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) (getActivity()).getApplication()).getAppComponent().inject(this);
        }

        allAccounts = true;
        account = database.getAccountDao().all().get(0);
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(database.getTransactionDao().getMinDate());
        DateTimeHelper.resetTime(calendar);
        startDate = calendar.getTime();
        calendar.setTime(database.getTransactionDao().getMaxDate());
        DateTimeHelper.resetTime(calendar);
        endDate = calendar.getTime();
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        unbinder = ButterKnife.bind(this, view);

        allAccountsCheckBox.setChecked(allAccounts);
        accountButton.setText(account.getName());
        java.text.DateFormat dateFormat = DateFormat.getDateFormat(getActivity());
        startDateTextView.setText(dateFormat.format(startDate));
        endDateTextView.setText(dateFormat.format(endDate));
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (!positiveResult)
            return;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.all_accounts)
    void allAccountsChanged(boolean flag) {
        allAccounts = flag;
        accountIncludeView.setVisibility(allAccounts ? View.GONE : View.VISIBLE);
    }

    @OnClick(R.id.transaction_edit_account)
    void accountClick() {
        AccountSelectionDialogFragment.select(getParentFragmentManager(), account.getId())
                .doOnSuccess(x -> {
                    account = x;
                    accountButton.setText(x.getName());
                })
                .subscribe();
    }

    @OnClick({R.id.start_date, R.id.end_date})
    void dateClick(View v) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(v.getId() == R.id.start_date ? startDate : endDate);
        if (getContext() != null) {
            DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                    (datePicker, year, month, dayOfMonth) -> {
                        Calendar calendar2 = Calendar.getInstance(Locale.getDefault());
                        calendar.setTime(v.getId() == R.id.start_date ? startDate : endDate);
                        calendar2.set(Calendar.YEAR, year);
                        calendar2.set(Calendar.MONTH, month);
                        calendar2.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        if (v.getId() == R.id.start_date) {
                            startDate = calendar2.getTime();
                        } else {
                            endDate = calendar2.getTime();
                        }
                        java.text.DateFormat dateFormat = DateFormat.getDateFormat(getActivity());
                        startDateTextView.setText(dateFormat.format(startDate));
                        endDateTextView.setText(dateFormat.format(endDate));
                    },
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        }
    }

    @OnTouch({R.id.start_date, R.id.end_date})
    boolean dateTimeTouch(TextView v, MotionEvent event) {
        final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

        final Drawable[] drawables = v.getCompoundDrawables();
        if (drawables.length > 0 && event.getAction() == MotionEvent.ACTION_UP) {
            if (event.getX() <= drawables[DRAWABLE_LEFT].getBounds().width()) {
                v.callOnClick();
                return true;
            } else {
                return v.performClick();
            }
        }
        return false;
    }
}
