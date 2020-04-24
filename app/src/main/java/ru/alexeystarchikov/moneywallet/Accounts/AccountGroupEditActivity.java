package ru.alexeystarchikov.moneywallet.Accounts;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class AccountGroupEditActivity extends SingleFragmentActivity {

    private static final String EXTRA_ACCOUNT_GROUP_ID = AccountEditActivity.class.getName() + ".ACCOUNT_GROUP_ID";

    public static Intent newIntent(Context packageContext) {
        return newIntent(packageContext, 0);
    }

    public static Intent newIntent(Context packageContext, int accountGroupId) {
        Intent intent = new Intent(packageContext, AccountGroupEditActivity.class);
        intent.putExtra(EXTRA_ACCOUNT_GROUP_ID, accountGroupId);
        return intent;
    }

    @Override
    protected Fragment createFragment() {
        int accountId = getIntent().getExtras() != null
                ? getIntent().getExtras().getInt(EXTRA_ACCOUNT_GROUP_ID)
                : 0;
        return AccountGroupEditFragment.newInstance(accountId);
    }
}
