package ru.alexeystarchikov.moneywallet.helpers

import androidx.activity.ComponentActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.models.Theme

object AppThemeHelper {
    @JvmStatic
    fun changeTheme(activity: AppCompatActivity) {
        val theme = PreferenceManager.getDefaultSharedPreferences(activity)
            .getString(PreferencesHelper.APP_THEME, "Default")
        when (Theme.fromString(theme!!)) {
            Theme.Light -> {
                activity.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }

            Theme.Dark -> {
                activity.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_YES
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }

            Theme.System -> {
                activity.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
        }
    }

    @Composable
    @JvmStatic
    fun ComponentActivity.isDarkTheme(): Boolean {
        val theme = PreferenceManager.getDefaultSharedPreferences(this)
            .getString(PreferencesHelper.APP_THEME, "Default")
        return when (Theme.fromString(theme!!)) {
            Theme.Light -> false

            Theme.Dark -> true

            Theme.System -> isSystemInDarkTheme()
        }
    }
}
