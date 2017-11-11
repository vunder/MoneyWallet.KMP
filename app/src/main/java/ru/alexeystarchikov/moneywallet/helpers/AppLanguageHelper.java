package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;
import android.preference.PreferenceManager;

import java.util.Locale;

/**
 * Created by alexe on 11.11.2017.
 */

public class AppLanguageHelper {

    public static void changeLanguage(Context context) {
        String language = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext()).getString("app_language", "Default");
        if (!language.equals("Default")) {
            Locale myLocale = new Locale(language);
            Locale.setDefault(myLocale);
            android.content.res.Configuration config = new android.content.res.Configuration();
            config.locale = myLocale;
            context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
        }
    }

}
