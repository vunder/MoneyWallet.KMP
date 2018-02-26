package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.support.annotation.NonNull;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.subjects.PublishSubject;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.ReviewType;
import ru.alexeystarchikov.moneywallet.Services.Notifications.NotificationService;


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
    private Disposable mNotificationSubscriber;
    private PublishSubject<String> mPreferencesObservable = PublishSubject.create();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        updateValues();

        PreferenceManager.getDefaultSharedPreferences(getActivity().getApplicationContext())
                .registerOnSharedPreferenceChangeListener(this);

        mPreferencesObservable
                .debounce(500, TimeUnit.MILLISECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(o -> {
                    updateValues();
                    updateView(getView());
                });
    }

    //private final LifecycleProvider<Lifecycle.Event> provider = AndroidLifecycle.createLifecycleProvider(this);

    @Override
    public void onResume() {
        super.onResume();
        mNotificationSubscriber = mNotificationService.queue()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(pair -> {
                    updateValues();
                    updateView(getView());
                });
    }

    @Override
    public void onPause() {
        if (mNotificationSubscriber != null && !mNotificationSubscriber.isDisposed()) {
            mNotificationSubscriber.dispose();
        }
        super.onPause();
    }

    private void updateValues() {
        if (getContext() != null) {
            mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            mDayIncome = BigDecimal.valueOf(preferences.getLong("review_day_income_val", 0), preferences.getInt("review_day_income_scale", 0));
            mDayExpense = BigDecimal.valueOf(preferences.getLong("review_day_expense_val", 0), preferences.getInt("review_day_expense_scale", 0));
            mWeekIncome = BigDecimal.valueOf(preferences.getLong("review_week_income_val", 0), preferences.getInt("review_week_income_scale", 0));
            mWeekExpense = BigDecimal.valueOf(preferences.getLong("review_week_expense_val", 0), preferences.getInt("review_week_expense_scale", 0));
            mMonthIncome = BigDecimal.valueOf(preferences.getLong("review_month_income_val", 0), preferences.getInt("review_month_income_scale", 0));
            mMonthExpense = BigDecimal.valueOf(preferences.getLong("review_month_expense_val", 0), preferences.getInt("review_month_expense_scale", 0));
            mTotalBalance = BigDecimal.valueOf(preferences.getLong("review_total_balance_val", 0), preferences.getInt("review_total_balance_scale", 0));
        }
    }

    private void updateView(View view) {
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

        view.findViewById(R.id.button_review_add_transaction).setOnClickListener(v -> {
            Intent transactionIntent = TransactionActivity.newIntent(getContext());
            startActivity(transactionIntent);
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

        view.findViewById(R.id.review_total_balance);

        updateView(view);

        return  view;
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
}
