package ru.alexeystarchikov.moneywallet.helpers;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Option;
import ru.alexeystarchikov.moneywallet.R;

public final class PreferencesHelper {

    public static final String PRO_VERSION = "pro_version";
    public static final String SMALL_DONATION = "small_donation";
    public static final String MEDIUM_DONATION = "medium_donation";
    public static final String BIG_DONATION = "big_donation";
    public static final String PRO_VERSION_AVAILABILITY = "has_pro_version";

    public static final String LAST_USED_ACCOUNT_ID = "last_used_account_id";

    @SuppressLint("HardwareIds")
    public static void fillDefaultValues(Context context) {
        PreferenceManager.setDefaultValues(context, R.xml.preferences_application, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_transactions, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_database, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_synchronization, false);
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (!sharedPreferences.contains("sync_device_name") ||
                sharedPreferences.getString("sync_device_name", null) == null) {
            sharedPreferences.edit().putString(
                    "sync_device_name",
                    Settings.Secure.getString(context.getContentResolver(),
                            Settings.Secure.ANDROID_ID)).apply();
        }
    }

    private static final String APPLICATION_PREFIX = "application.";

    public static void restoreValues(Activity activity, List<Option> options) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity.getApplicationContext());
        SharedPreferences.Editor editor = preferences.edit();
        for (Option option : options) {
            switch (option.getName().toLowerCase()) {
                case APPLICATION_PREFIX + "theme":
                    editor.putString("app_theme", option.getValue());
                    break;
                case APPLICATION_PREFIX + "language":
                    if (option.getValue() != null && option.getValue().length() > 0) {
                        editor.putString("app_language", option.getValue().substring(0, 2));
                    } else {
                        editor.remove("app_language");
                    }
                    break;
                case APPLICATION_PREFIX + "lastusedaccountid":
                    editor.putInt(LAST_USED_ACCOUNT_ID, Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lastusedcategoryid":
                    editor.putInt("last_used_category_id", Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lastusedtransferaccountid":
                    editor.putInt("last_used_transfer_account_id", Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lastusedprojectid":
                    editor.putInt("last_used_project_id", Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "accountsorder":
                    List<String> ids = new ArrayList<>();
                    for (String pair : option.getValue().split("&")) {
                        ids.add(pair.split("=")[1]);
                    }
                    editor.putString("accounts_order", TextUtils.join(",", ids));
                    break;
                case APPLICATION_PREFIX + "viewclosedaccount":
                    editor.putBoolean("show_closed_accounts", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "activatereceiversearch":
                    editor.putBoolean("activate_receiver_search", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "activatecategorysearch":
                    editor.putBoolean("activate_category_search", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "activateprojectsearch":
                    editor.putBoolean("activate_project_search", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "defaultlocationusage":
                    editor.putBoolean("default_location_usage", Boolean.parseBoolean(option.getValue()));
                    break;
            }
        }
        //Removing review data
        editor
                .remove("review_day_income_val")
                .remove("review_day_income_scale")
                .remove("review_day_expense_val")
                .remove("review_day_expense_scale")
                .remove("review_week_income_val")
                .remove("review_week_income_scale")
                .remove("review_week_expense_val")
                .remove("review_week_expense_scale")
                .remove("review_month_income_val")
                .remove("review_month_income_scale")
                .remove("review_month_expense_val")
                .remove("review_month_expense_scale")
                .remove("review_total_balance_val")
                .remove("review_total_balance_scale")
                .remove("review_last_update_date");
        editor.apply();
    }

    public static int getLastUsedAccountId(SharedPreferences preferences, MoneyWalletDatabase db) {
        int accountId = preferences.getInt(LAST_USED_ACCOUNT_ID, 0);
        if (accountId > 0 && db.getAccountDao().get(accountId) == null) {
            accountId = 0;
            preferences.edit().remove(LAST_USED_ACCOUNT_ID).apply();
        }
        return accountId;
    }

}
