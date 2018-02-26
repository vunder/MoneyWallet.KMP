package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.support.v4.app.Fragment;

import ru.alexeystarchikov.moneywallet.Models.ReviewType;

public class TransactionListActivity extends SingleFragmentActivity {

    private static final String EXTRA_REVIEW_TYPE = TransactionListActivity.class.getName() + "REVIEW_TYPE";

    public static Intent newIntent(Context packageContext, ReviewType reviewType) {
        Intent intent = new Intent(packageContext, TransactionListActivity.class);
        intent.putExtra(EXTRA_REVIEW_TYPE, reviewType.ordinal());
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        ReviewType reviewType = getIntent() != null && getIntent().getExtras() != null ?
                ReviewType.values()[getIntent().getExtras().getInt(EXTRA_REVIEW_TYPE)] :
                ReviewType.MonthExpense;
        if (reviewType == ReviewType.DayIncome) {
            setTitle(R.string.review_title_day_incomes);
        } else if (reviewType == ReviewType.DayExpense) {
            setTitle(R.string.review_title_day_expenses);
        } else if (reviewType == ReviewType.WeekIncome) {
            setTitle(R.string.review_title_week_incomes);
        } else if (reviewType == ReviewType.WeekExpense) {
            setTitle(R.string.review_title_week_expenses);
        } else if (reviewType == ReviewType.MonthIncome) {
            setTitle(R.string.review_title_month_incomes);
        } else if (reviewType == ReviewType.MonthExpense) {
            setTitle(R.string.review_title_month_expenses);
        }
        return TransactionListFragment.newInstance(reviewType);
    }
}
