package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.support.v4.app.Fragment;
import android.view.Menu;

/**
 * Created by alexe on 01.10.2017.
 */

public class AccountDetailsActivity extends SingleFragmentActivity {

    private static final String EXTRA_ACCOUNT_ID = AccountDetailsActivity.class.getName() + "ACCOUNT_ID";

    public static Intent newIntent(Context packageContext, int currencyId) {
        Intent intent = new Intent(packageContext, AccountDetailsActivity.class);
        intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int accountId = getIntent().getExtras().getInt(EXTRA_ACCOUNT_ID);
        return AccountDetailsFragment.newInstance(accountId);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_account_details, menu);
        return true;
    }

}
