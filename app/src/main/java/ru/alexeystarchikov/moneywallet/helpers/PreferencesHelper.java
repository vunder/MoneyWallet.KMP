package ru.alexeystarchikov.moneywallet.helpers;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.text.TextUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Option;
import ru.alexeystarchikov.moneywallet.R;

public final class PreferencesHelper {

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
                    editor.putInt("last_used_account_id", Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lastusedcategoryid":
                    editor.putInt("last_used_category_id", Integer.parseInt(option.getValue()));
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
                case APPLICATION_PREFIX + "daylyincome":
                    double value = Double.parseDouble(option.getValue());
                    BigDecimal decimal = BigDecimal.valueOf(value);
                    editor.putLong("review_day_income_val", decimal.longValue());
                    editor.putInt("review_day_income_scale", decimal.scale());
                    break;
                case APPLICATION_PREFIX + "daylyspend":
                    value = Double.parseDouble(option.getValue());
                    decimal = BigDecimal.valueOf(value);
                    editor.putLong("review_day_expense_val", decimal.unscaledValue().longValue());
                    editor.putInt("review_day_expense_scale", decimal.scale());
                    break;
                case APPLICATION_PREFIX + "weeklyincome":
                    value = Double.parseDouble(option.getValue());
                    decimal = BigDecimal.valueOf(value);
                    editor.putLong("review_week_income_val", decimal.unscaledValue().longValue());
                    editor.putInt("review_week_income_scale", decimal.scale());
                    break;
                case APPLICATION_PREFIX + "weeklyspend":
                    value = Double.parseDouble(option.getValue());
                    decimal = BigDecimal.valueOf(value);
                    editor.putLong("review_week_expense_val", decimal.unscaledValue().longValue());
                    editor.putInt("review_week_expense_scale", decimal.scale());
                    break;
                case APPLICATION_PREFIX + "monthlyincome":
                    value = Double.parseDouble(option.getValue());
                    decimal = BigDecimal.valueOf(value);
                    editor.putLong("review_month_income_val", decimal.unscaledValue().longValue());
                    editor.putInt("review_month_income_scale", decimal.scale());
                    break;
                case APPLICATION_PREFIX + "monthlyspend":
                    value = Double.parseDouble(option.getValue());
                    decimal = BigDecimal.valueOf(value);
                    editor.putLong("review_month_expense_val", decimal.unscaledValue().longValue());
                    editor.putInt("review_month_expense_scale", decimal.scale());
                    break;
                case APPLICATION_PREFIX + "totalbalance":
                    value = Double.parseDouble(option.getValue());
                    decimal = BigDecimal.valueOf(value);
                    editor.putLong("review_total_balance_val", decimal.unscaledValue().longValue());
                    editor.putInt("review_total_balance_scale", decimal.scale());
                    break;
            }
        }
        editor.apply();
    }

}
