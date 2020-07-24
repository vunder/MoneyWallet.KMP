package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.math.BigDecimal;
import java.util.Date;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class TransactionActivity extends SingleFragmentActivity {

    private static final String EXTRA_TRANSACTION_ID = TransactionActivity.class.getName() + ".TRANSACTION_ID";
    private static final String EXTRA_SCHEDULED_TRANSACTION_ID = TransactionActivity.class.getName() + ".SCHEDULED_TRANSACTION_ID";
    private static final String EXTRA_DUPLICATE = TransactionActivity.class.getName() + ".DUPLICATE";
    private static final String EXTRA_EDIT_AND_EXECUTE = TransactionActivity.class.getName() + ".EDIT_AND_EXECUTE";
    private static final String EXTRA_DATE = TransactionActivity.class.getName() + ".DATE";
    private static final String EXTRA_AMOUNT = TransactionActivity.class.getName() + ".AMOUNT";
    private static final String EXTRA_ACCOUNT_ID = TransactionActivity.class.getName() + ".ACCOUNT_ID";
    static final String EXTRA_RECEIPT_INFO = TransactionActivity.class.getName() + ".RECEIPT_INFO";

    public static Intent newIntent(Context packageContext) {
        return newIntent(packageContext, 0);
    }

    public static Intent newIntent(Context packageContext, int transactionId) {
        return newIntent(packageContext, transactionId, false);
    }

    public static Intent newIntentForAccount(Context packageContext, int accountId) {
        Intent intent = newIntent(packageContext);
        intent.putExtra(EXTRA_ACCOUNT_ID, accountId);
        return intent;
    }

    public static Intent newIntent(Context packageContext, int transactionId, boolean duplicate) {
        Intent intent = new Intent(packageContext, TransactionActivity.class);
        intent.putExtra(EXTRA_TRANSACTION_ID, transactionId);
        intent.putExtra(EXTRA_DUPLICATE, duplicate);
        return intent;
    }

    public static Intent newIntent(Context packageContext, Date date, BigDecimal amount, String receiptInfo) {
        Intent intent = newIntent(packageContext, 0);
        intent.putExtra(EXTRA_DATE, date);
        intent.putExtra(EXTRA_AMOUNT, amount);
        intent.putExtra(EXTRA_RECEIPT_INFO, receiptInfo);
        return intent;
    }

    public static Intent newScheduledIntent(Context packageContext, Date date) {
        return newScheduledIntent(packageContext, 0, false, date);
    }

    public static Intent newScheduledIntent(Context packageContext, int scheduledTransactionId) {
        return newScheduledIntent(packageContext, scheduledTransactionId, false);
    }

    public static Intent newScheduledIntent(Context packageContext, int scheduledTransactionId, boolean duplicate) {
        return newScheduledIntent(packageContext, scheduledTransactionId, duplicate, null);
    }

    public static Intent newScheduledIntent(Context packageContext, int scheduledTransactionId, boolean duplicate, @Nullable Date date) {
        Intent intent = new Intent(packageContext, TransactionActivity.class);
        intent.putExtra(EXTRA_SCHEDULED_TRANSACTION_ID, scheduledTransactionId);
        intent.putExtra(EXTRA_DUPLICATE, duplicate);
        if (date != null)
            intent.putExtra(EXTRA_DATE, date);
        return intent;
    }

    public static Intent newScheduleExecuteIntent(Context packageContext, int scheduledTransactionId) {
        Intent intent = new Intent(packageContext, TransactionActivity.class);
        intent.putExtra(EXTRA_SCHEDULED_TRANSACTION_ID, scheduledTransactionId);
        intent.putExtra(EXTRA_EDIT_AND_EXECUTE, true);
        return intent;
    }

    @Override
    protected Fragment createFragment() {
        setResult(Activity.RESULT_OK);
        int transactionId = 0;
        boolean isSchedule = false;
        boolean isDuplicate = false;
        Integer accountId = null;
        boolean isExecute = false;
        Date date = null;
        if (getIntent() != null && getIntent().getExtras() != null) {
            Bundle extras = getIntent().getExtras();
            if (extras.containsKey(EXTRA_DATE) && extras.containsKey(EXTRA_AMOUNT)) {
                return TransactionFragment.Companion.newInstance(
                        (Date) extras.getSerializable(EXTRA_DATE),
                        (BigDecimal) extras.getSerializable(EXTRA_AMOUNT),
                        extras.getString(EXTRA_RECEIPT_INFO, null));
            } else {
                transactionId = extras.containsKey(EXTRA_TRANSACTION_ID) ?
                        extras.getInt(EXTRA_TRANSACTION_ID) :
                        extras.getInt(EXTRA_SCHEDULED_TRANSACTION_ID);
                isSchedule = extras.containsKey(EXTRA_SCHEDULED_TRANSACTION_ID);
                isDuplicate = extras.getBoolean(EXTRA_DUPLICATE, false);
                if (extras.containsKey(EXTRA_ACCOUNT_ID)) {
                    accountId = extras.getInt(EXTRA_ACCOUNT_ID);
                }
                isExecute = extras.getBoolean(EXTRA_EDIT_AND_EXECUTE, false);
                if (extras.containsKey(EXTRA_DATE))
                    date = (Date) extras.getSerializable(EXTRA_DATE);
            }
        }

        return TransactionFragment.Companion.newInstance(
                transactionId,
                isSchedule,
                isDuplicate,
                accountId,
                isExecute,
                date
        );
    }
}
