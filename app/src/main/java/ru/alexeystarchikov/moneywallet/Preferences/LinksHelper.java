package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.graphics.drawable.Icon;
import android.os.Build;

import androidx.annotation.RequiresApi;

import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionActivity;

public class LinksHelper {
    static final String HAS_INFO = "shortcut_info";
    public static final String CONFIRM = "extra_confirm";
    public static final String CATEGORY = "extra_category";
    public static final String PROJECT = "extra_project";
    public static final String RECEIVER = "extra_receiver";
    public static final String MEMO = "extra_memo";
    public static final String AMOUNT = "extra_amount";
    public static final String ACCOUNT = "extra_account";

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    public static ShortcutInfo transactionToShortcut(Context context, Transaction transaction) {
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setPackage(BuildConfig.APPLICATION_ID)
                .setClass(context, TransactionActivity.class)
                .putExtra(HAS_INFO, true);
        intent.putExtra(CONFIRM, transaction.isConfirmed());
        if (transaction.getCategoryId() != null)
            intent.putExtra(CATEGORY, transaction.getCategoryId());
        if (transaction.getReceiverId() != null)
            intent.putExtra(RECEIVER, transaction.getReceiverId());
        if (transaction.getProjectId() != null)
            intent.putExtra(PROJECT, transaction.getProjectId());
        intent.putExtra(MEMO, transaction.getMemo());
        intent.putExtra(AMOUNT, transaction.getAmount().doubleValue());
        intent.putExtra(ACCOUNT, transaction.getAccountId());
        return new ShortcutInfo.Builder(context, Integer.toString(transaction.getId()))
                .setShortLabel("Short " + transaction.getId())
                .setLongLabel("Long title " + transaction.getId())
                .setIcon(Icon.createWithResource(context, R.drawable.ic_add_shortcut_24dp))
                .setIntent(intent)
                .build();
    }
}
