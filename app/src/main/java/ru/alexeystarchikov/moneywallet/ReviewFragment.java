package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.annotation.NonNull;

import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.leinardi.android.speeddial.SpeedDialView;

import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Hashtable;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.fragment.app.Fragment;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.subjects.PublishSubject;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.ReviewType;
import ru.alexeystarchikov.moneywallet.Services.Notifications.NotificationService;
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService;
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo;
import ru.alexeystarchikov.moneywallet.helpers.ReviewHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;

public class ReviewFragment extends Fragment
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    public static ReviewFragment newInstance() {
        ReviewFragment fragment = new ReviewFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public ReviewFragment() {
        // Required empty public constructor
    }

    @Inject
    NotificationService mNotificationService;
    @Inject
    MoneyWalletDatabase mDatabase;

    private Currency mCurrency;
    private BigDecimal mDayIncome;
    private BigDecimal mDayExpense;
    private BigDecimal mWeekIncome;
    private BigDecimal mWeekExpense;
    private BigDecimal mMonthIncome;
    private BigDecimal mMonthExpense;
    private BigDecimal mTotalBalance;
    //    private Disposable mNotificationSubscriber;
    private PublishSubject<String> mPreferencesObservable = PublishSubject.create();
    private Disposable mDisposable;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        updateValues();

        if (getContext() != null) {
            PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext())
                    .registerOnSharedPreferenceChangeListener(this);
        }

        mDisposable = mPreferencesObservable
                .debounce(500, TimeUnit.MILLISECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(o -> {
                    if (getContext() != null) {
                        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
                        if (preferences.contains("review_total_balance_val")) {
                            readValues(preferences);
                        } else {
                            updateValues();
                        }
                        updateView(getView());
                    }
                });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    //private final LifecycleProvider<Lifecycle.Event> provider = AndroidLifecycle.createLifecycleProvider(this);

    @Override
    public void onResume() {
        super.onResume();
//        mNotificationSubscriber = mNotificationService.queue()
//                .observeOn(AndroidSchedulers.mainThread())
//                .subscribe(pair -> {
//                    readValues();
//                    updateView(getView());
//                });
    }

    @Override
    public void onPause() {
//        if (mNotificationSubscriber != null && !mNotificationSubscriber.isDisposed()) {
//            mNotificationSubscriber.dispose();
//        }
        super.onPause();
    }

    private void updateValues() {
        if (getContext() != null) {
            mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            if (preferences.contains("review_last_update_date")) {
                calendar.setTimeInMillis(preferences.getLong("review_last_update_date", 0));
            } else {
                calendar.setTimeInMillis(preferences.getLong("review_last_update_date", 0));
                calendar.set(1900, 0, 0);
            }
            ReviewHelper reviewHelper = new ReviewHelper();
            if (calendar.getTime().before(reviewHelper.getDayStart()) ||
                    calendar.getTime().after(reviewHelper.getDayEnd()) ||
                    calendar.getTime().before(reviewHelper.getWeekStart()) ||
                    calendar.getTime().after(reviewHelper.getWeekEnd()) ||
                    calendar.getTime().before(reviewHelper.getMonthStart()) ||
                    calendar.getTime().after(reviewHelper.getMonthEnd())) {
                StringBuilder incomesQuery = new StringBuilder()
                        .append("SELECT total(\"Transaction\".Amount * (")
                        .append(SQLQueryHelper.getCurrencyRateStatement())
                        .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount > 0)");
                StringBuilder expensesQuery = new StringBuilder()
                        .append("SELECT total(\"Transaction\".Amount * (")
                        .append(SQLQueryHelper.getCurrencyRateStatement())
                        .append(")) FROM \"Transaction\" JOIN Account ON AccountID=AccountAccountID WHERE (Date>=?) AND (Date<?) AND (ConsiderBalance=1) AND (OtherTransactionTransactionID IS NULL) AND (Amount < 0)");
                SharedPreferences.Editor editor = preferences.edit();
                if (calendar.getTime().before(reviewHelper.getDayStart()) || calendar.getTime().after(reviewHelper.getDayEnd())) {
                    Cursor cursor = mDatabase.query(incomesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getDayStart()), DateTypeConverter.toString(reviewHelper.getDayEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mDayIncome = BigDecimal.valueOf(cursor.getDouble(0));
                        editor
                                .putLong("review_day_income_val", mDayIncome.unscaledValue().longValue())
                                .putInt("review_day_income_scale", mDayIncome.scale());
                    }
                    cursor = mDatabase.query(expensesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getDayStart()), DateTypeConverter.toString(reviewHelper.getDayEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mDayExpense = BigDecimal.valueOf(cursor.getDouble(0));
                        editor
                                .putLong("review_day_expense_val", mDayExpense.unscaledValue().longValue())
                                .putInt("review_day_expense_scale", mDayExpense.scale());
                    }
                }
                if (calendar.getTime().before(reviewHelper.getWeekStart()) || calendar.getTime().after(reviewHelper.getWeekEnd())) {
                    Cursor cursor = mDatabase.query(incomesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getWeekStart()), DateTypeConverter.toString(reviewHelper.getWeekEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mWeekIncome = BigDecimal.valueOf(cursor.getDouble(0));
                        editor
                                .putLong("review_week_income_val", mWeekIncome.unscaledValue().longValue())
                                .putInt("review_week_income_scale", mWeekIncome.scale());
                    }
                    cursor = mDatabase.query(expensesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getWeekStart()), DateTypeConverter.toString(reviewHelper.getWeekEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mWeekExpense = BigDecimal.valueOf(cursor.getDouble(0));
                        editor
                                .putLong("review_week_expense_val", mWeekExpense.unscaledValue().longValue())
                                .putInt("review_week_expense_scale", mWeekExpense.scale());
                    }
                }
                if (calendar.getTime().before(reviewHelper.getMonthStart()) || calendar.getTime().after(reviewHelper.getMonthEnd())) {
                    Cursor cursor = mDatabase.query(incomesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getMonthStart()), DateTypeConverter.toString(reviewHelper.getMonthEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mMonthIncome = BigDecimal.valueOf(cursor.getDouble(0));
                        editor
                                .putLong("review_month_income_val", mMonthIncome.unscaledValue().longValue())
                                .putInt("review_month_income_scale", mMonthIncome.scale());
                    }
                    cursor = mDatabase.query(expensesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getMonthStart()), DateTypeConverter.toString(reviewHelper.getMonthEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mMonthExpense = BigDecimal.valueOf(cursor.getDouble(0));
                        editor
                                .putLong("review_month_expense_val", mMonthExpense.unscaledValue().longValue())
                                .putInt("review_month_expense_scale", mMonthExpense.scale());
                    }
                }
                //Total amount
                String totalBalanceQuery = "SELECT total(Amount * (" +
                        SQLQueryHelper.getCurrencyRateStatementForCurrency("CurrencyCurrencyID", "'now'") +
                        ")) FROM " +
                        "(SELECT AccountAccountID, total(Amount) AS \"Amount\", Account.CurrencyCurrencyID AS CurrencyCurrencyID FROM \"Transaction\" " +
                        "INNER JOIN Account ON Account.AccountID=\"Transaction\".AccountAccountID " +
                        "WHERE Account.ConsiderBalance=1 " +
                        "GROUP BY AccountAccountID)";
                Cursor cursor = mDatabase.query(totalBalanceQuery, null);
                if (cursor != null && cursor.moveToNext()) {
                    mTotalBalance = BigDecimal.valueOf(cursor.getDouble(0));
                    editor
                            .putLong("review_total_balance_val", mTotalBalance.unscaledValue().longValue())
                            .putInt("review_total_balance_scale", mTotalBalance.scale());
                }
                editor.putLong("review_last_update_date", Calendar.getInstance(Locale.getDefault()).getTimeInMillis())
                        .apply();
            }
            readValues(preferences);
        }
    }

    private void readValues(SharedPreferences preferences) {
        mDayIncome = BigDecimal.valueOf(preferences.getLong("review_day_income_val", 0), preferences.getInt("review_day_income_scale", 0));
        mDayExpense = BigDecimal.valueOf(preferences.getLong("review_day_expense_val", 0), preferences.getInt("review_day_expense_scale", 0));
        mWeekIncome = BigDecimal.valueOf(preferences.getLong("review_week_income_val", 0), preferences.getInt("review_week_income_scale", 0));
        mWeekExpense = BigDecimal.valueOf(preferences.getLong("review_week_expense_val", 0), preferences.getInt("review_week_expense_scale", 0));
        mMonthIncome = BigDecimal.valueOf(preferences.getLong("review_month_income_val", 0), preferences.getInt("review_month_income_scale", 0));
        mMonthExpense = BigDecimal.valueOf(preferences.getLong("review_month_expense_val", 0), preferences.getInt("review_month_expense_scale", 0));
        mTotalBalance = BigDecimal.valueOf(preferences.getLong("review_total_balance_val", 0), preferences.getInt("review_total_balance_scale", 0));
    }

    private void updateView(View view) {
        if (view != null) {
            TextView dayIncomeTextView = view.findViewById(R.id.review_incomes_day);
            dayIncomeTextView.setText(mCurrency.amountToText(mDayIncome));

            TextView dayExpenseTextView = view.findViewById(R.id.review_expenses_day);
            dayExpenseTextView.setText(mCurrency.amountToText(mDayExpense));

            TextView weekIncomeTextView = view.findViewById(R.id.review_incomes_week);
            weekIncomeTextView.setText(mCurrency.amountToText(mWeekIncome));

            TextView weekExpenseTextView = view.findViewById(R.id.review_expenses_week);
            weekExpenseTextView.setText(mCurrency.amountToText(mWeekExpense));

            TextView monthIncomeTextView = view.findViewById(R.id.review_incomes_month);
            monthIncomeTextView.setText(mCurrency.amountToText(mMonthIncome));

            TextView monthExpenseTextView = view.findViewById(R.id.review_expenses_month);
            monthExpenseTextView.setText(mCurrency.amountToText(mMonthExpense));

            TextView totalBalanceTextView = view.findViewById(R.id.review_total_balance);
            totalBalanceTextView.setText(mCurrency.amountToText(mTotalBalance));
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_review, container, false);

        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        ((TextView) view.findViewById(R.id.review_day_title)).setText(
                new SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.getTime())
        );

        ((TextView) view.findViewById(R.id.review_week_title)).setText(
                String.format(Locale.getDefault(), getString(R.string.review_week_text), calendar.get(Calendar.WEEK_OF_YEAR))
        );

        ((TextView) view.findViewById(R.id.review_month_title)).setText(
                new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.getTime())
        );

        SpeedDialView speedDialView = view.findViewById(R.id.button_review_add_transaction);
        speedDialView.inflate(R.menu.menu_review_add_action);
//        speedDialView.setOnChangeListener(new SpeedDialView.OnChangeListener() {
//            @Override
//            public boolean onMainActionSelected() {
//                //Creating regular transaction on click
//                Intent transactionIntent = TransactionActivity.newIntent(getContext());
//                startActivity(transactionIntent);
//                return false;
//            }
//
//            @Override
//            public void onToggleChanged(boolean isOpen) {
//
//            }
//        });
        speedDialView.setOnActionSelectedListener(actionItem -> {
            switch (actionItem.getId()) {
                case R.id.add_transaction:
                    Intent transactionIntent = TransactionActivity.newIntent(getContext());
                    startActivity(transactionIntent);
                    break;
                case R.id.add_scheduled_transaction:
                    Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), 0);
                    startActivity(scheduledTransactionIntent);
                    break;
                case R.id.scan_qrcode:
                    ScannerHelper.startScanActivity(this);
                    break;
            }
            return false;
        });

        view.findViewById(R.id.review_incomes_day).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.newIntent(getContext(), ReviewType.DayIncome);
            startActivity(intent);
        });
        view.findViewById(R.id.review_expenses_day).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.newIntent(getContext(), ReviewType.DayExpense);
            startActivity(intent);
        });
        view.findViewById(R.id.review_incomes_week).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.newIntent(getContext(), ReviewType.WeekIncome);
            startActivity(intent);
        });
        view.findViewById(R.id.review_expenses_week).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.newIntent(getContext(), ReviewType.WeekExpense);
            startActivity(intent);
        });
        view.findViewById(R.id.review_incomes_month).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.newIntent(getContext(), ReviewType.MonthIncome);
            startActivity(intent);
        });
        view.findViewById(R.id.review_expenses_month).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.newIntent(getContext(), ReviewType.MonthExpense);
            startActivity(intent);
        });
        view.findViewById(R.id.review_total_balance).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.newIntent(getContext(), ReviewType.Total);
            startActivity(intent);
        });

        view.findViewById(R.id.review_total_balance);

        updateView(view);

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.startsWith("review_") && (key.endsWith("_val") || key.endsWith("_scale"))) {
            mPreferencesObservable.onNext(key);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        ScannerHelper.processScanResult(this, requestCode, resultCode, data);
    }
}
