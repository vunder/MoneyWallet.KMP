package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleObserver;

public class AccountDetailsActivity extends SingleFragmentActivity implements LifecycleObserver {

    public static final String EXTRA_ACCOUNT_ID = AccountDetailsActivity.class.getName() + ".ACCOUNT_ID";

    public static Intent newIntent(Context packageContext, int currencyId) {
        Intent intent = new Intent(packageContext, AccountDetailsActivity.class);
        intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
        return intent;
    }

    @Override
    protected Fragment createFragment() {
        int accountId = getIntent().getExtras() != null
                ? getIntent().getExtras().getInt(EXTRA_ACCOUNT_ID) :
                0;
        return AccountDetailsFragment.newInstance(accountId);
    }

}
