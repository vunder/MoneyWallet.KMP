package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.view.KeyEvent;

public class TransactionActivity extends SingleFragmentActivity {

    private static final String EXTRA_TRANSACTION_ID = TransactionActivity.class.getName() + ".TRANSACTION_ID";
    private static final String EXTRA_SCHEDULED_TRANSACTION_ID = TransactionActivity.class.getName() + ".SCHEDULED_TRANSACTION_ID";
    private static final String EXTRA_DUPLICATE = TransactionActivity.class.getName() + ".DUPLICATE";

    public static Intent newIntent(Context packageContext) {
        return  newIntent(packageContext, 0);
    }

    public static Intent newIntent(Context packageContext, int transactionId) {
        return newIntent(packageContext, transactionId, false);
    }

    public static Intent newIntent(Context packageContext, int transactionId, boolean duplicate) {
        Intent intent = new Intent(packageContext, TransactionActivity.class);
        intent.putExtra(EXTRA_TRANSACTION_ID, transactionId);
        intent.putExtra(EXTRA_DUPLICATE, duplicate);
        return  intent;
    }

    public static Intent newScheduledIntent(Context packageContext, int scheduledTransactionId) {
        return newScheduledIntent(packageContext, scheduledTransactionId, false);
    }

    public static Intent newScheduledIntent(Context packageContext, int scheduledTransactionId, boolean duplicate) {
        Intent intent = new Intent(packageContext, TransactionActivity.class);
        intent.putExtra(EXTRA_SCHEDULED_TRANSACTION_ID, scheduledTransactionId);
        intent.putExtra(EXTRA_DUPLICATE, duplicate);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int transactionId = 0;
        boolean isSchedule = false;
        boolean isDuplicate = false;
        if (getIntent() != null && getIntent().getExtras() != null) {
            transactionId = getIntent().getExtras().containsKey(EXTRA_TRANSACTION_ID) ?
                    getIntent().getExtras().getInt(EXTRA_TRANSACTION_ID) :
                    getIntent().getExtras().getInt(EXTRA_SCHEDULED_TRANSACTION_ID);
            isSchedule = getIntent().getExtras().containsKey(EXTRA_SCHEDULED_TRANSACTION_ID);
            isDuplicate = getIntent().getExtras().getBoolean(EXTRA_DUPLICATE, false);
        }

        return TransactionFragment.newInstance(
                transactionId,
                isSchedule,
                isDuplicate
        );
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            FragmentManager fm = getSupportFragmentManager();
            TransactionFragment fragment = (TransactionFragment) fm.findFragmentById(R.id.fragment_container);
            if (fragment != null) {
                if (!fragment.onBackPressed())
                    return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }
}
