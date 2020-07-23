package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.RequiresApi;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionActivity;

public class ShortcutsHelper {
    private static final String ID = "shortcut_ID";
    private static final String SHORT_TITLE = "short_title";
    private static final String LONG_TITLE = "long_title";
    private static final String HAS_INFO = "shortcut_info";
    private static final String CONFIRM = "extra_confirm";
    private static final String CATEGORY = "extra_category";
    private static final String PROJECT = "extra_project";
    private static final String RECEIVER = "extra_receiver";
    private static final String MEMO = "extra_memo";
    private static final String AMOUNT = "extra_amount";
    private static final String ACCOUNT = "extra_account";
    private static final String TAGS = "extra_tags";

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    static ShortcutInfo transactionToShortcut(Context context, String id, String shortText, String longText, Transaction transaction, List<String> tags) {
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setPackage(BuildConfig.APPLICATION_ID)
                .setClass(context, TransactionActivity.class);
        setData(intent, transaction, tags);
        intent.putExtra(ID, id);
        return new ShortcutInfo.Builder(context, id)
                .setShortLabel(shortText)
                .setLongLabel(longText)
                .setIcon(Icon.createWithResource(context, R.drawable.ic_add_shortcut_24dp))
                .setIntent(intent)
                .build();
    }

    public static void setData(Intent intent, Transaction transaction, List<String> tags) {
        intent
                .putExtra(HAS_INFO, true)
                .putExtra(CONFIRM, transaction.isConfirmed());
        if (transaction.getCategoryId() != null)
            intent.putExtra(CATEGORY, transaction.getCategoryId());
        if (transaction.getReceiverId() != null)
            intent.putExtra(RECEIVER, transaction.getReceiverId());
        if (transaction.getProjectId() != null)
            intent.putExtra(PROJECT, transaction.getProjectId());
        intent
                .putExtra(MEMO, transaction.getMemo())
                .putExtra(AMOUNT, transaction.getAmount().doubleValue())
                .putExtra(ACCOUNT, transaction.getAccountId())
                .putExtra(TAGS, tags.toArray(new String[0]));
    }

    public static Transaction bundleToTransaction(Bundle bundle) {
        Transaction transaction = new Transaction();
        transaction.setConfirmed(bundle.getBoolean(ShortcutsHelper.CONFIRM, false));
        if (bundle.containsKey(ShortcutsHelper.CATEGORY)) {
            transaction.setCategoryId(bundle.getInt(ShortcutsHelper.CATEGORY));
        }
        if (bundle.containsKey(ShortcutsHelper.RECEIVER)) {
            transaction.setReceiverId(bundle.getInt(ShortcutsHelper.RECEIVER));
        }
        if (bundle.containsKey(ShortcutsHelper.PROJECT)) {
            transaction.setProjectId(bundle.getInt(ShortcutsHelper.PROJECT));
        }
        transaction.setMemo(bundle.getString(ShortcutsHelper.MEMO));
        transaction.setAmount(BigDecimal.valueOf(bundle.getDouble(ShortcutsHelper.AMOUNT)));
        transaction.setAccountId(bundle.getInt(ShortcutsHelper.ACCOUNT));
        return transaction;
    }

    public static List<String> bundleToTags(Bundle bundle) {
        String[] tags = bundle.getStringArray(TAGS);
        return tags != null ? Arrays.asList(tags) : Collections.emptyList();
    }

    public static boolean hasData(Bundle bundle) {
        return bundle != null && bundle.getBoolean(HAS_INFO);
    }

    public static String getId(Bundle bundle) {
        return bundle.getString(ID);
    }

    public static void setId(Bundle bundle, String id) {
        bundle.putString(ID, id);
    }

    public static void setId(Intent intent, String id) {
        intent.putExtra(ID, id);
    }

    static String getShortTitle(Bundle bundle) {
        return bundle.getString(SHORT_TITLE);
    }

    static void setShortTitle(Intent intent, String title) {
        intent.putExtra(SHORT_TITLE, title);
    }

    static String getLongTitle(Bundle bundle) {
        return bundle.getString(LONG_TITLE);
    }

    static void setLongTitle(Intent intent, String title) {
        intent.putExtra(LONG_TITLE, title);
    }

    static Integer getCategoryId(Bundle bundle) {
        return bundle.containsKey(CATEGORY) ? bundle.getInt(CATEGORY) : null;
    }

    static Integer getReceiverId(Bundle bundle) {
        return bundle.containsKey(RECEIVER) ? bundle.getInt(RECEIVER) : null;
    }

    static Integer getProjectId(Bundle bundle) {
        return bundle.containsKey(PROJECT) ? bundle.getInt(PROJECT) : null;
    }

    static int getAccountId(Bundle bundle) {
        return bundle.getInt(ACCOUNT, 0);
    }

    static boolean getConfirmed(Bundle bundle) {
        return bundle.getBoolean(CONFIRM, false);
    }

    static String getMemo(Bundle bundle) {
        return bundle.getString(MEMO, null);
    }

    static BigDecimal getAmount(Bundle bundle) {
        return BigDecimal.valueOf(bundle.getDouble(AMOUNT, 0));
    }

    static List<String> getTags(Bundle bundle) {
        String[] tags = bundle.getStringArray(TAGS);
        return tags != null ? Arrays.asList(tags) : null;
    }
}
