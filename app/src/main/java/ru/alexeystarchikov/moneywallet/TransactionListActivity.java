package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.support.v4.app.Fragment;

public class TransactionListActivity extends SingleFragmentActivity {

    private static final String EXTRA_REVIEW_TYPE = TransactionListActivity.class.getName() + "REVIEW_TYPE";

    public static Intent newIntent(Context packageContext, int reviewType) {
        Intent intent = new Intent(packageContext, TransactionListActivity.class);
        intent.putExtra(EXTRA_REVIEW_TYPE, reviewType);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int currencyId = getIntent().getExtras().getInt(EXTRA_REVIEW_TYPE);
        return TransactionListFragment.newInstance(currencyId);
    }
}
