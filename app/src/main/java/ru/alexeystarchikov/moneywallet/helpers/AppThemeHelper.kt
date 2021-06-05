package ru.alexeystarchikov.moneywallet.helpers

import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.models.Theme.Companion.fromString

object AppThemeHelper {
    @JvmStatic
    fun changeTheme(activity: AppCompatActivity) {
        val theme = PreferenceManager.getDefaultSharedPreferences(activity).getString(PreferencesHelper.APP_THEME, "Default")
        when (fromString(theme!!)) {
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
}