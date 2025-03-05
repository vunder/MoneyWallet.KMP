package ru.alexeystarchikov.moneywallet.main_screen.application

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage

@OptIn(FlowPreview::class)
class AppRateStorageImpl(context: Context) : AppRateStorage {
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                context,
                "android_rate_pref_file"
            )
        ),
        produceFile = { context.preferencesDataStoreFile(PREFS_NAME) }
    )

    override suspend fun isFirstLaunch(): Boolean =
        _preferences.data
            .map { it[PREF_KEY_INSTALL_DATE] ?: 0 }
            .map { it == 0L }
            .first()

    override suspend fun getInstallDate(): Long =
        _preferences.data
            .map { it[PREF_KEY_INSTALL_DATE] ?: 0 }
            .first()

    override suspend fun setInstallDate() {
        _preferences.edit { it[PREF_KEY_INSTALL_DATE] = Clock.System.now().toEpochMilliseconds() }
    }

    override suspend fun getLaunchTimes(): Int =
        _preferences.data
            .map { it[PREF_KEY_LAUNCH_TIMES] ?: 0 }
            .first()

    override suspend fun increaseLaunchTimes() {
        _preferences.edit { it[PREF_KEY_LAUNCH_TIMES] = (it[PREF_KEY_LAUNCH_TIMES] ?: 0) + 1 }
    }

    override suspend fun getIsAgreeShowDialog(): Boolean =
        _preferences.data
            .map { it[PREF_KEY_IS_AGREE_SHOW_DIALOG] ?: true }
            .first()

    override suspend fun setAgreeShowDialog(value: Boolean) {
        _preferences.edit { it[PREF_KEY_IS_AGREE_SHOW_DIALOG] = value }
    }

    override suspend fun getRemindInterval(): Long =
        _preferences.data
            .map { it[PREF_KEY_REMIND_INTERVAL] ?: 0 }
            .first()

    override suspend fun setRemindInterval() {
        _preferences.edit {
            it -= PREF_KEY_REMIND_INTERVAL
            it[PREF_KEY_REMIND_INTERVAL] = Clock.System.now().toEpochMilliseconds()
        }
    }

    override val changesFlow: Flow<Unit> = _preferences.data
        .drop(1)
        .debounce(50)
        .map {}

    private companion object {
        const val PREFS_NAME = "ApplicationRateDialogPreferences"

        val PREF_KEY_INSTALL_DATE = longPreferencesKey("android_rate_install_date")
        val PREF_KEY_LAUNCH_TIMES = intPreferencesKey("android_rate_launch_times")
        val PREF_KEY_IS_AGREE_SHOW_DIALOG =
            booleanPreferencesKey("android_rate_is_agree_show_dialog")
        val PREF_KEY_REMIND_INTERVAL =
            longPreferencesKey("android_rate_remind_interval")
    }
}