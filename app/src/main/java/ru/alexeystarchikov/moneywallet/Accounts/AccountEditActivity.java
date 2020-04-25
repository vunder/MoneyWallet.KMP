package ru.alexeystarchikov.moneywallet.Accounts;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class AccountEditActivity extends SingleFragmentActivity {

    private static final String EXTRA_ACCOUNT_ID = AccountEditActivity.class.getName() + ".ACCOUNT_ID";

    public static Intent newIntent(Context packageContext) {
        return newIntent(packageContext, 0);
    }

    public static Intent newIntent(Context packageContext, int accountId) {
        Intent intent = new Intent(packageContext, AccountEditActivity.class);
        intent.putExtra(EXTRA_ACCOUNT_ID, accountId);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int accountId = getIntent().getExtras() != null
                ? getIntent().getExtras().getInt(EXTRA_ACCOUNT_ID)
                : 0;
        return AccountEditFragment.newInstance(accountId);
    }

}
