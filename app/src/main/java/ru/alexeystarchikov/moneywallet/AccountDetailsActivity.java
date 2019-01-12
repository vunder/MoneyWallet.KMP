package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import ru.alexeystarchikov.moneywallet.Services.TransactionsSynchronizationService;
import ru.alexeystarchikov.moneywallet.Services.TransactionsWatcherService;

public class AccountDetailsActivity extends SingleFragmentActivity {

    public static final String EXTRA_ACCOUNT_ID = AccountDetailsActivity.class.getName() + ".ACCOUNT_ID";
    public static final String START_SERVICE = AccountDetailsActivity.class.getName() + ".START_SERVICE";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle bundle = getIntent().getExtras();
        if (bundle != null && bundle.getBoolean(START_SERVICE, false)) {
            //Start services
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                startService(new Intent(this, TransactionsWatcherService.class));
                startService(new Intent(this, TransactionsSynchronizationService.class));
            } else {
                startForegroundService(new Intent(this, TransactionsWatcherService.class));
                startForegroundService(new Intent(this, TransactionsSynchronizationService.class));
            }
        }
    }

    @Override
    protected void onDestroy() {
        Bundle bundle = getIntent().getExtras();
        if (bundle != null && bundle.getBoolean(START_SERVICE, false) && isTaskRoot()) {
            //Stop services
            stopService(new Intent(this, TransactionsWatcherService.class));
            stopService(new Intent(this, TransactionsSynchronizationService.class));
        }
        super.onDestroy();
    }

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
