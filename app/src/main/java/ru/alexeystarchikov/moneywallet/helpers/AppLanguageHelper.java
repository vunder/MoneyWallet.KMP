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
            Locale myLocale = new Locale(language.substring(0, 2));//truncating language to first two chart to get
            // language only, without region information
            Locale.setDefault(myLocale);
            android.content.res.Configuration config = new android.content.res.Configuration();
            config.locale = myLocale;
            context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
        }
    }

}
