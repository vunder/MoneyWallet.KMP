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

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;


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

    private static final String FIELD_DAY_INCOME = "DAY_INCOME";
    private static final String FIELD_DAY_EXPENSE = "DAY_EXPENSE";
    private static final String FIELD_WEEK_INCOME = "WEEK_INCOME";
    private static final String FIELD_WEEK_EXPENSE = "WEEK_EXPENSE";
    private static final String FIELD_MONTH_INCOME = "MONTH_INCOME";
    private static final String FIELD_MONTH_EXPENSE = "MONTH_EXPENSE";
    private static final String FIELD_TOTAL_BALANCE = "TOTAL_BALANCE";

    private Currency mCurrency;
    private BigDecimal mDayIncome;
    private BigDecimal mDayExpense;
    private BigDecimal mWeekIncome;
    private BigDecimal mWeekExpense;
    private BigDecimal mMonthIncome;
    private BigDecimal mMonthExpense;
    private BigDecimal mTotalBalance;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
        if (savedInstanceState != null) {
            mDayIncome = (BigDecimal)savedInstanceState.getSerializable(FIELD_DAY_INCOME);
            mDayExpense = (BigDecimal)savedInstanceState.getSerializable(FIELD_DAY_EXPENSE);
            mWeekIncome = (BigDecimal)savedInstanceState.getSerializable(FIELD_WEEK_INCOME);
            mWeekExpense = (BigDecimal)savedInstanceState.getSerializable(FIELD_WEEK_EXPENSE);
            mMonthIncome = (BigDecimal)savedInstanceState.getSerializable(FIELD_MONTH_INCOME);
            mMonthExpense = (BigDecimal)savedInstanceState.getSerializable(FIELD_MONTH_EXPENSE);
            mTotalBalance = (BigDecimal)savedInstanceState.getSerializable(FIELD_TOTAL_BALANCE);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_review, container, false);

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

        view.findViewById(R.id.button_review_add_transaction).setOnClickListener(v -> {
            Intent transactionIntent = TransactionActivity.newIntent(getContext());
            startActivity(transactionIntent);
        });

        return  view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(FIELD_DAY_INCOME, mDayIncome);
        outState.putSerializable(FIELD_DAY_EXPENSE, mDayExpense);
        outState.putSerializable(FIELD_WEEK_INCOME, mWeekIncome);
        outState.putSerializable(FIELD_WEEK_EXPENSE, mWeekExpense);
        outState.putSerializable(FIELD_MONTH_INCOME, mMonthIncome);
        outState.putSerializable(FIELD_MONTH_EXPENSE, mMonthExpense);
        outState.putSerializable(FIELD_TOTAL_BALANCE, mTotalBalance);
    }

}
