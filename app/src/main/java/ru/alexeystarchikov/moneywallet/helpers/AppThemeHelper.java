package ru.alexeystarchikov.moneywallet.helpers;

import android.app.Activity;
import android.preference.PreferenceManager;

import ru.alexeystarchikov.moneywallet.Models.Theme;
import ru.alexeystarchikov.moneywallet.R;

public class AppThemeHelper {
    public static void changeTheme(Activity activity) {
        String theme = PreferenceManager.getDefaultSharedPreferences(activity.getApplicationContext()).getString("app_theme", "Default");
        switch (Theme.fromString(theme)) {
            case Light:
                activity.setTheme(R.style.LightTheme);
                break;
            case Dark:
                activity.setTheme(R.style.DarkTheme);
                break;
        }
    }
}
