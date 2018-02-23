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
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import javax.inject.Inject;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Services.Notifications.NotificationService;


/**
 * A simple {@link Fragment} subclass.
 * Activities that contain this fragment must implement the
 * Use the {@link ReviewFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class ReviewFragment extends Fragment {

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

    private Currency mCurrency;
    private BigDecimal mDayIncome;
    private BigDecimal mDayExpense;
    private BigDecimal mWeekIncome;
    private BigDecimal mWeekExpense;
    private BigDecimal mMonthIncome;
    private BigDecimal mMonthExpense;
    private BigDecimal mTotalBalance;
    private Disposable mSubscriber;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        updateView();
    }

    //private final LifecycleProvider<Lifecycle.Event> provider = AndroidLifecycle.createLifecycleProvider(this);

    @Override
    public void onResume() {
        super.onResume();
        mSubscriber = mNotificationService.queue()
                //.compose(provider.bindToLifecycle())
                .subscribeOn(AndroidSchedulers.mainThread())
                .subscribe(pair -> updateView());
    }

    @Override
    public void onPause() {
        mSubscriber.dispose();
        super.onPause();
    }

    private void updateView() {
        if (getContext() != null) {
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
            mCurrency = db.getCurrencyDao().getMainCurrency();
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

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_review, container, false);

        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        ((TextView) view.findViewById(R.id.review_day_title)).setText(
                new SimpleDateFormat("dd MMM", Locale.getDefault()).format(calendar.getTime())
        );

        TextView dayIncomeTextView = view.findViewById(R.id.review_incomes_day);
        dayIncomeTextView.setText(mCurrency.amountToText(mDayIncome));

        TextView dayExpenseTextView = view.findViewById(R.id.review_expenses_day);
        dayExpenseTextView.setText(mCurrency.amountToText(mDayExpense));

        ((TextView) view.findViewById(R.id.review_week_title)).setText(
                String.format(Locale.getDefault(), getString(R.string.review_week_text), calendar.get(Calendar.WEEK_OF_YEAR))
        );

        TextView weekIncomeTextView = view.findViewById(R.id.review_incomes_week);
        weekIncomeTextView.setText(mCurrency.amountToText(mWeekIncome));

        TextView weekExpenseTextView = view.findViewById(R.id.review_expenses_week);
        weekExpenseTextView.setText(mCurrency.amountToText(mWeekExpense));

        ((TextView) view.findViewById(R.id.review_month_title)).setText(
                new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(calendar.getTime())
        );

        TextView monthIncomeTextView = view.findViewById(R.id.review_incomes_month);
        monthIncomeTextView.setText(mCurrency.amountToText(mMonthIncome));

        TextView monthExpenseTextView = view.findViewById(R.id.review_expenses_month);
        monthExpenseTextView.setText(mCurrency.amountToText(mMonthExpense));

        TextView totalBalanceTextView = view.findViewById(R.id.review_total_balance);
        totalBalanceTextView.setText(mCurrency.amountToText(mTotalBalance));

        view.findViewById(R.id.button_review_add_transaction).setOnClickListener(v -> {
            Intent transactionIntent = TransactionActivity.newIntent(getContext());
            startActivity(transactionIntent);
        });

        return  view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
    }

}
