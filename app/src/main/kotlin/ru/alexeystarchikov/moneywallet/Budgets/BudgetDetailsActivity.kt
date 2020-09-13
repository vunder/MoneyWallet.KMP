package ru.alexeystarchikov.moneywallet.Budgets;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class BudgetDetailsActivity extends SingleFragmentActivity {

    private static final String EXTRA_BUDGET_ID = BudgetDetailsActivity.class.getName() + "BUDGET_ID";

    public static Intent newIntent(Context packageContext, int budgetId) {
        Intent intent = new Intent(packageContext, BudgetDetailsActivity.class);
        intent.putExtra(EXTRA_BUDGET_ID, budgetId);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int budgetId = getIntent() != null && getIntent().getExtras() != null ?
                getIntent().getExtras().getInt(EXTRA_BUDGET_ID) :
                0;
        return BudgetDetailsFragment.newInstance(budgetId);
    }

}
