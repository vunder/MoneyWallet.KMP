package ru.alexeystarchikov.moneywallet.helpers;

import android.app.Activity;
import android.preference.PreferenceManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import ru.alexeystarchikov.moneywallet.Models.Theme;
import ru.alexeystarchikov.moneywallet.R;

public class AppThemeHelper {
    public static void changeTheme(AppCompatActivity activity) {
        String theme = PreferenceManager.getDefaultSharedPreferences(activity).getString(PreferencesHelper.APP_THEME, "Default");
        if (theme != null) {
            switch (Theme.fromString(theme)) {
                case Light:
                    activity.getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
//                    activity.setTheme(R.style.LightTheme);
                    break;
                case Dark:
                    activity.getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
//                    activity.setTheme(R.style.DarkTheme);
                    break;
                case Default:
                    activity.getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
//                    activity.setTheme(R.style.AppTheme);
                    break;
            }
        }
    }
}
