package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import java.util.Locale;

public class AppLanguageHelper {

    public static void changeLanguage(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        String language = preferences.getString("app_language", "System");
        if (!language.equals("System")) {
            if (language.equals("Default")) {
                preferences.edit().putString("app_language", "System").apply();
                return;
            }
            if (language.length() == 2) {
                if (language.equals("ru")) {
                    language = "ru-RU";
                } else if (language.equals("en")) {
                    language = "en-US";
                } else {
                    language = "System";
                }
                preferences.edit().putString("app_language", language).apply();
                return;
            }

            Locale myLocale = new Locale(language.substring(0, 2));//truncating language to first two chart to get
            // language only, without region information
            Locale.setDefault(myLocale);
            android.content.res.Configuration config = new android.content.res.Configuration();
            config.locale = myLocale;
            context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
        }
    }

}
