package ru.alexeystarchikov.moneywallet.main_screen.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import java.util.Date

@OptIn(FlowPreview::class)
class AppRateStorageImpl(context: Context) : AppRateStorage, SharedPreferences.OnSharedPreferenceChangeListener {
    private val preferences = context.getSharedPreferences(PREF_FILE_NAME, Context.MODE_PRIVATE)
    private val _changes = MutableStateFlow(0)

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

    override val changesFlow: Flow<Unit>
        get() = _changes.debounce(50).map {}

    companion object {
        private const val PREF_FILE_NAME = "android_rate_pref_file"
        private const val PREF_KEY_INSTALL_DATE = "android_rate_install_date"
        private const val PREF_KEY_LAUNCH_TIMES = "android_rate_launch_times"
        private const val PREF_KEY_IS_AGREE_SHOW_DIALOG = "android_rate_is_agree_show_dialog"
        private const val PREF_KEY_REMIND_INTERVAL = "android_rate_remind_interval"
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        _changes.update { it + 1 }
    }

    init {
        preferences.registerOnSharedPreferenceChangeListener(this)
    }
}