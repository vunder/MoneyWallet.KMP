package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.support.v4.app.Fragment;

public class AccountEditActivity extends SingleFragmentActivity {

    private static final String EXTRA_ACCOUNT_ID = AccountEditActivity.class.getName() + ".ACCOUNT_ID";

    public static Intent newIntent(Context packageContext, int currencyId) {
        Intent intent = new Intent(packageContext, AccountDetailsActivity.class);
        intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int accountId = getIntent().getExtras().getInt(EXTRA_ACCOUNT_ID);
        return AccountEditFragment.newInstance(accountId);
    }

}
