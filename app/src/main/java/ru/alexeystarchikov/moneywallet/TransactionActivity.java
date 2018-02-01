package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.support.v4.app.Fragment;
import android.text.TextUtils;

import java.io.Serializable;
import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Transaction;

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
        Intent intent = new Intent(packageContext, TransactionActivity.class);
        intent.putExtra(EXTRA_SCHEDULED_TRANSACTION_ID, scheduledTransactionId);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int transactionId = getIntent().getExtras().containsKey(EXTRA_TRANSACTION_ID) ?
                getIntent().getExtras().getInt(EXTRA_TRANSACTION_ID) :
                getIntent().getExtras().getInt(EXTRA_SCHEDULED_TRANSACTION_ID);

        return TransactionFragment.newInstance(
                transactionId,
                getIntent().getExtras().containsKey(EXTRA_SCHEDULED_TRANSACTION_ID),
                getIntent().getExtras().getBoolean(EXTRA_DUPLICATE, false)
        );
    }

}
