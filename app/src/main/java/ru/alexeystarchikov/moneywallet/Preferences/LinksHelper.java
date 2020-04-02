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

@RequiresApi(api = Build.VERSION_CODES.N_MR1)
public class LinksHelper {
    public static ShortcutInfo transactionToShortcut(Context context, Transaction transaction) {
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setPackage(BuildConfig.APPLICATION_ID)
                .setClass(context, TransactionActivity.class)
                .putExtra("shortcut_info", true);
        intent.putExtra("extra_confirm", transaction.isConfirmed());
        if (transaction.getCategoryId() != null)
            intent.putExtra("extra_category", transaction.getCategoryId());
        if (transaction.getReceiverId() != null)
            intent.putExtra("extra_receiver", transaction.getReceiverId());
        if (transaction.getProjectId() != null)
            intent.putExtra("extra_project", transaction.getProjectId());
        intent.putExtra("extra_memo", transaction.getMemo());
        intent.putExtra("extra_amount", transaction.getAmount().doubleValue());
        intent.putExtra("extra_account", transaction.getAccountId());
        return new ShortcutInfo.Builder(context, Integer.toString(transaction.getId()))
                .setShortLabel("Short " + transaction.getId())
                .setLongLabel("Long title " + transaction.getId())
                .setIcon(Icon.createWithResource(context, R.drawable.ic_add_shortcut_24dp))
                .setIntent(intent)
                .build();
    }
}
