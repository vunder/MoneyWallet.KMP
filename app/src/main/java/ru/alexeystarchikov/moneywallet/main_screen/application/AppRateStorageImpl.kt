package ru.alexeystarchikov.moneywallet.main_screen.application

import android.content.Context
import androidx.core.content.edit
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import java.util.Date

class AppRateStorageImpl(context: Context) : AppRateStorage {
    private val preferences = context.getSharedPreferences(PREF_FILE_NAME, Context.MODE_PRIVATE)

    override fun isFirstLaunch(): Boolean =
        preferences.getLong(PREF_KEY_INSTALL_DATE, 0) == 0L

    override fun getInstallDate(): Long =
        preferences.getLong(PREF_KEY_INSTALL_DATE, 0)

    override fun setInstallDate() =
        preferences.edit { putLong(PREF_KEY_INSTALL_DATE, Date().time) }

    override fun getLaunchTimes(): Int =
        preferences.getInt(PREF_KEY_LAUNCH_TIMES, 0)

    override fun setLaunchTimes(value: Int) =
        preferences.edit { putInt(PREF_KEY_LAUNCH_TIMES, value) }

    override fun getIsAgreeShowDialog(): Boolean =
        preferences.getBoolean(PREF_KEY_IS_AGREE_SHOW_DIALOG, true)

    override fun setAgreeShowDialog(value: Boolean) =
        preferences.edit { putBoolean(PREF_KEY_IS_AGREE_SHOW_DIALOG, value) }

    override fun getRemindInterval(): Long =
        preferences.getLong(PREF_KEY_REMIND_INTERVAL, 0)

    override fun setRemindInterval() =
        preferences.edit {
            remove(PREF_KEY_REMIND_INTERVAL)
            putLong(PREF_KEY_REMIND_INTERVAL, Date().time)
        }

    companion object {
        private const val PREF_FILE_NAME = "android_rate_pref_file"
        private const val PREF_KEY_INSTALL_DATE = "android_rate_install_date"
        private const val PREF_KEY_LAUNCH_TIMES = "android_rate_launch_times"
        private const val PREF_KEY_IS_AGREE_SHOW_DIALOG = "android_rate_is_agree_show_dialog"
        private const val PREF_KEY_REMIND_INTERVAL = "android_rate_remind_interval"
    }
}