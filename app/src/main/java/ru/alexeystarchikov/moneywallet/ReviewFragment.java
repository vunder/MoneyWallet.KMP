package ru.alexeystarchikov.moneywallet;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;

import androidx.annotation.NonNull;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import com.leinardi.android.speeddial.SpeedDialView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.subjects.PublishSubject;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.models.ReviewType;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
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
    MoneyWalletDatabase mDatabase;

    private Currency mCurrency;
    private BigDecimal mDayIncome = BigDecimal.ZERO;
    private BigDecimal mDayIncomeOld = BigDecimal.ZERO;
    private BigDecimal mDayExpense = BigDecimal.ZERO;
    private BigDecimal mDayExpenseOld = BigDecimal.ZERO;
    private BigDecimal mWeekIncome = BigDecimal.ZERO;
    private BigDecimal mWeekIncomeOld = BigDecimal.ZERO;
    private BigDecimal mWeekExpense = BigDecimal.ZERO;
    private BigDecimal mWeekExpenseOld = BigDecimal.ZERO;
    private BigDecimal mMonthIncome = BigDecimal.ZERO;
    private BigDecimal mMonthIncomeOld = BigDecimal.ZERO;
    private BigDecimal mMonthExpense = BigDecimal.ZERO;
    private BigDecimal mMonthExpenseOld = BigDecimal.ZERO;
    private BigDecimal mTotalBalance = BigDecimal.ZERO;
    private BigDecimal mTotalBalanceOld = BigDecimal.ZERO;
    private PublishSubject<String> mPreferencesObservable = PublishSubject.create();
    private Disposable mDisposable;
    private ScannerHelper.ScanQRCodeLifecycleObserver observer;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            observer = new ScannerHelper.ScanQRCodeLifecycleObserver(
                    getActivity().getActivityResultRegistry(),
                    result -> ScannerHelper.processScanResult(getActivity(), result.getResultCode(), result.getData())
            );
            getLifecycle().addObserver(observer);
        }

        updateValues();
        //Reassigning values to avoid animation at startup
        mDayIncomeOld = mDayIncome;
        mDayExpenseOld = mDayExpense;
        mWeekIncomeOld = mWeekIncome;
        mWeekExpenseOld = mWeekExpense;
        mMonthIncomeOld = mMonthIncome;
        mMonthExpenseOld = mMonthExpense;
        mTotalBalanceOld = mTotalBalance;

        if (getContext() != null) {
            PreferenceManager.getDefaultSharedPreferences(getContext())
                    .registerOnSharedPreferenceChangeListener(this);
        }

        mDisposable = mPreferencesObservable
                .debounce(800, TimeUnit.MILLISECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(o -> {
                    if (getContext() != null) {
                        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                        if (preferences.contains("review_total_balance")) {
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

    private void updateValues() {
        if (getContext() != null) {
            mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            boolean preserveDecimals = preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            mCurrency.setPreserveDecimals(preserveDecimals);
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
                        mDayIncomeOld = mDayIncome;
                        mDayIncome = BigDecimal.valueOf(cursor.getDouble(0));
                        editor.putString("review_day_income", mDayIncome.toString());
                    }
                    cursor = mDatabase.query(expensesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getDayStart()), DateTypeConverter.toString(reviewHelper.getDayEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mDayExpenseOld = mDayExpense;
                        mDayExpense = BigDecimal.valueOf(cursor.getDouble(0));
                        editor.putString("review_day_expense", mDayExpense.toString());
                    }
                }
                if (calendar.getTime().before(reviewHelper.getWeekStart()) || calendar.getTime().after(reviewHelper.getWeekEnd())) {
                    Cursor cursor = mDatabase.query(incomesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getWeekStart()), DateTypeConverter.toString(reviewHelper.getWeekEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mWeekIncomeOld = mWeekIncome;
                        mWeekIncome = BigDecimal.valueOf(cursor.getDouble(0));
                        editor.putString("review_week_income", mWeekIncome.toString());
                    }
                    cursor = mDatabase.query(expensesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getWeekStart()), DateTypeConverter.toString(reviewHelper.getWeekEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mWeekExpenseOld = mWeekExpense;
                        mWeekExpense = BigDecimal.valueOf(cursor.getDouble(0));
                        editor.putString("review_week_expense", mWeekExpense.toString());
                    }
                }
                if (calendar.getTime().before(reviewHelper.getMonthStart()) || calendar.getTime().after(reviewHelper.getMonthEnd())) {
                    Cursor cursor = mDatabase.query(incomesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getMonthStart()), DateTypeConverter.toString(reviewHelper.getMonthEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mMonthIncomeOld = mMonthIncome;
                        mMonthIncome = BigDecimal.valueOf(cursor.getDouble(0));
                        editor.putString("review_month_income", mMonthIncome.toString());
                    }
                    cursor = mDatabase.query(expensesQuery.toString(), new Object[]{DateTypeConverter.toString(reviewHelper.getMonthStart()), DateTypeConverter.toString(reviewHelper.getMonthEnd())});
                    if (cursor != null && cursor.moveToNext()) {
                        mMonthExpenseOld = mMonthExpense;
                        mMonthExpense = BigDecimal.valueOf(cursor.getDouble(0));
                        editor.putString("review_month_expense", mMonthExpense.toString());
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
                    mTotalBalanceOld = mTotalBalance;
                    mTotalBalance = BigDecimal.valueOf(cursor.getDouble(0));
                    editor.putString("review_total_balance", mTotalBalance.toString());
                }
                editor.putLong("review_last_update_date", Calendar.getInstance(Locale.getDefault()).getTimeInMillis())
                        .apply();
            }
            readValues(preferences);
        }
    }

    private void readValues(SharedPreferences preferences) {
        mDayIncomeOld = mDayIncome;
        mDayIncome = new BigDecimal(preferences.getString("review_day_income", "0"));
        mDayExpenseOld = mDayExpense;
        mDayExpense = new BigDecimal(preferences.getString("review_day_expense", "0"));
        mWeekIncomeOld = mWeekIncome;
        mWeekIncome = new BigDecimal(preferences.getString("review_week_income", "0"));
        mWeekExpenseOld = mWeekExpense;
        mWeekExpense = new BigDecimal(preferences.getString("review_week_expense", "0"));
        mMonthIncomeOld = mMonthIncome;
        mMonthIncome = new BigDecimal(preferences.getString("review_month_income", "0"));
        mMonthExpenseOld = mMonthExpense;
        mMonthExpense = new BigDecimal(preferences.getString("review_month_expense", "0"));
        mTotalBalanceOld = mTotalBalance;
        mTotalBalance = new BigDecimal(preferences.getString("review_total_balance", "0"));
    }

    private void updateView(View view) {
        if (view != null) {
            if (mCurrency == null) {
                mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
                if (getContext() != null) {
                    boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                    mCurrency.setPreserveDecimals(preserveDecimals);
                }
            }
            if (mCurrency == null) {
                return;
            }
            TimeInterpolator interpolator = new DecelerateInterpolator();
            TextView dayIncomeTextView = view.findViewById(R.id.review_incomes_day);
            ValueAnimator dayIncomeValueAnimator = ValueAnimator.ofFloat(mDayIncomeOld.floatValue(), mDayIncome.floatValue());
            dayIncomeValueAnimator.setDuration(500);
            dayIncomeValueAnimator.setInterpolator(interpolator);
            dayIncomeValueAnimator.addUpdateListener(valueAnimator -> {
                if (mCurrency != null) {
                    float f = (float) valueAnimator.getAnimatedValue();
                    if (!Float.isInfinite(f) && !Float.isNaN(f))
                        dayIncomeTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(f)));
                }
            });
            dayIncomeValueAnimator.start();

            TextView dayExpenseTextView = view.findViewById(R.id.review_expenses_day);
            ValueAnimator dayExpenseValueAnimator = ValueAnimator.ofFloat(mDayExpenseOld.floatValue(), mDayExpense.floatValue());
            dayExpenseValueAnimator.setDuration(500);
            dayExpenseValueAnimator.setInterpolator(interpolator);
            dayExpenseValueAnimator.addUpdateListener(valueAnimator1 -> {
                if (mCurrency != null) {
                    float f = (float) valueAnimator1.getAnimatedValue();
                    if (!Float.isInfinite(f) && !Float.isNaN(f))
                        dayExpenseTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(f)));
                }
            });
            dayExpenseValueAnimator.start();

            TextView weekIncomeTextView = view.findViewById(R.id.review_incomes_week);
            ValueAnimator weekIncomeValueAnimator = ValueAnimator.ofFloat(mWeekIncomeOld.floatValue(), mWeekIncome.floatValue());
            weekIncomeValueAnimator.setDuration(500);
            weekIncomeValueAnimator.setInterpolator(interpolator);
            weekIncomeValueAnimator.addUpdateListener(valueAnimator1 -> {
                if (mCurrency != null) {
                    float f = (float) valueAnimator1.getAnimatedValue();
                    if (!Float.isInfinite(f) && !Float.isNaN(f))
                        weekIncomeTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(f)));
                }
            });
            weekIncomeValueAnimator.start();

            TextView weekExpenseTextView = view.findViewById(R.id.review_expenses_week);
            ValueAnimator weekExpenseValueAnimator = ValueAnimator.ofFloat(mWeekExpenseOld.floatValue(), mWeekExpense.floatValue());
            weekExpenseValueAnimator.setDuration(500);
            weekExpenseValueAnimator.setInterpolator(interpolator);
            weekExpenseValueAnimator.addUpdateListener(valueAnimator1 -> {
                if (mCurrency != null) {
                    float f = (float) valueAnimator1.getAnimatedValue();
                    if (!Float.isInfinite(f) && !Float.isNaN(f))
                        weekExpenseTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(f)));
                }
            });
            weekExpenseValueAnimator.start();

            TextView monthIncomeTextView = view.findViewById(R.id.review_incomes_month);
            ValueAnimator monthIncomeValueAnimator = ValueAnimator.ofFloat(mMonthIncomeOld.floatValue(), mMonthIncome.floatValue());
            monthIncomeValueAnimator.setDuration(500);
            monthIncomeValueAnimator.setInterpolator(interpolator);
            monthIncomeValueAnimator.addUpdateListener(valueAnimator1 -> {
                if (mCurrency != null) {
                    float f = (float) valueAnimator1.getAnimatedValue();
                    if (!Float.isInfinite(f) && !Float.isNaN(f))
                        monthIncomeTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(f)));
                }
            });
            monthIncomeValueAnimator.start();

            TextView monthExpenseTextView = view.findViewById(R.id.review_expenses_month);
            ValueAnimator monthExpenseValueAnimator = ValueAnimator.ofFloat(mMonthExpenseOld.floatValue(), mMonthExpense.floatValue());
            monthExpenseValueAnimator.setDuration(500);
            monthExpenseValueAnimator.setInterpolator(interpolator);
            monthExpenseValueAnimator.addUpdateListener(valueAnimator1 -> {
                if (mCurrency != null) {
                    float f = (float) valueAnimator1.getAnimatedValue();
                    if (!Float.isInfinite(f) && !Float.isNaN(f))
                        monthExpenseTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(f)));
                }
            });
            monthExpenseValueAnimator.start();

            TextView totalBalanceTextView = view.findViewById(R.id.review_total_balance);
            ValueAnimator totalBalanceValueAnimator = ValueAnimator.ofFloat(mTotalBalanceOld.floatValue(), mTotalBalance.floatValue());
            totalBalanceValueAnimator.setDuration(500);
            totalBalanceValueAnimator.setInterpolator(interpolator);
            totalBalanceValueAnimator.addUpdateListener(valueAnimator1 -> {
                if (mCurrency != null) {
                    float f = (float) valueAnimator1.getAnimatedValue();
                    if (!Float.isInfinite(f) && !Float.isNaN(f))
                        totalBalanceTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(f)));
                }
            });
            totalBalanceValueAnimator.start();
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
            if (!mDatabase.getAccountDao().hasItems()) {
                if (getContext() != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.transaction_create_title)
                            .setMessage(R.string.transaction_cannot_create_without_accounts)
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show();
                }
                return false;
            }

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
                    observer.scan(getContext());
                    break;
            }
            return false;
        });

        view.findViewById(R.id.review_incomes_day).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.Companion.newIntent(getContext(), ReviewType.DayIncome);
            startActivity(intent);
        });
        view.findViewById(R.id.review_expenses_day).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.Companion.newIntent(getContext(), ReviewType.DayExpense);
            startActivity(intent);
        });
        view.findViewById(R.id.review_incomes_week).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.Companion.newIntent(getContext(), ReviewType.WeekIncome);
            startActivity(intent);
        });
        view.findViewById(R.id.review_expenses_week).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.Companion.newIntent(getContext(), ReviewType.WeekExpense);
            startActivity(intent);
        });
        view.findViewById(R.id.review_incomes_month).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.Companion.newIntent(getContext(), ReviewType.MonthIncome);
            startActivity(intent);
        });
        view.findViewById(R.id.review_expenses_month).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.Companion.newIntent(getContext(), ReviewType.MonthExpense);
            startActivity(intent);
        });
        view.findViewById(R.id.review_total_balance).setOnClickListener(v -> {
            Intent intent = TransactionListActivity.Companion.newIntent(getContext(), ReviewType.Total);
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
        if (key.startsWith("review_") && (key.endsWith("_income") || key.endsWith("_expense") || key.endsWith("_balance"))) {
            mPreferencesObservable.onNext(key);
        }
    }
}
