package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceRollback
import ru.alexeystarchikov.moneywallet.domain.prepareRollback
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum

class DatabasePreferenceAccessorImpl(
    dataStoreFactory: DataStoreFactory
) : DatabasePreferenceAccessor {
    private val _preferences = dataStoreFactory.create(DATABASE_PREFS_NAME)

    override suspend fun backup(): List<Option> {
        val data = _preferences.data.first()
        return listOfNotNull(
            data[AUTORUN_DATABASE_CHECK]?.let {
                Option("application.autorundatabasecheck", it.toString())
            },
            data[RESET_DATABASE_SETTINGS]?.let {
                Option("application.resetdatabasesettings", it)
            },
        )
    }

    override suspend fun prepareRollback(): List<PreferenceRollback> =
        listOf(_preferences.prepareRollback())

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.autorundatabasecheck" && !it.value.isNullOrBlank() }
                ?.let {
                    data[AUTORUN_DATABASE_CHECK] = it.value?.toBoolean() ?: true
                }
                ?: run { data.safeDelete(AUTORUN_DATABASE_CHECK) }
            options.firstOrNull { it.name == "application.resetdatabasesettings" && !it.value.isNullOrBlank() }
                ?.let { data[RESET_DATABASE_SETTINGS] = it.value!! }
                ?: run { data.safeDelete(RESET_DATABASE_SETTINGS) }
        }
    }

    override suspend fun setAutoBackup(value: Boolean) {
        _preferences.edit {
            it[DATABASE_AUTO_BACKUP] = value
            it[DATABASE_AUTO_BACKUP_FAILURES] = 0
        }
    }

    override val autoBackupFlow: Flow<Boolean> = _preferences.data
        .map { it[DATABASE_AUTO_BACKUP] ?: false }

    override suspend fun setAutoBackupPeriod(value: DaysEnum) {
        _preferences.edit {
            it[DATABASE_AUTO_BACKUP_PERIOD] = value.name
            it[DATABASE_AUTO_BACKUP_FAILURES] = 0
        }
    }

    override val autoBackupPeriodFlow: Flow<DaysEnum> = _preferences.data
        .map { it[DATABASE_AUTO_BACKUP_PERIOD] ?: DaysEnum.`3days`.name }
        .map { DaysEnum.valueOf(it) }

    override suspend fun setAutoBackupAuthProvider(value: CloudStorageAuthProvider) {
        _preferences.edit {
            it[DATABASE_AUTO_BACKUP_AUTH_PROVIDER] = value.name
            it[DATABASE_AUTO_BACKUP_FAILURES] = 0
        }
    }

    override val autoBackupAuthProviderFlow: Flow<CloudStorageAuthProvider> = _preferences.data
        .map { it[DATABASE_AUTO_BACKUP_AUTH_PROVIDER] ?: CloudStorageAuthProvider.Microsoft.name }
        .map {
            runCatching { CloudStorageAuthProvider.valueOf(it) }
                .getOrElse { CloudStorageAuthProvider.Microsoft }
        }

    override suspend fun setAutoBackupFailures(value: Int) {
        _preferences.edit { it[DATABASE_AUTO_BACKUP_FAILURES] = value }
    }

    override val autoBackupFailuresFlow: Flow<Int> = _preferences.data
        .map { it[DATABASE_AUTO_BACKUP_FAILURES] ?: 0 }

    override suspend fun setLastBackupDate(value: LocalDateTime) {
        _preferences.edit { it[LAST_BACKUP_DATE] = value.toString() }
    }

    override val lastBackupDateFlow: Flow<LocalDateTime?> = _preferences.data
        .map { it[LAST_BACKUP_DATE]?.let(LocalDateTime.Formats.ISO::parseOrNull) }

    override suspend fun setAutoRunDatabaseCheck(value: Boolean) {
        _preferences.edit { it[AUTORUN_DATABASE_CHECK] = value }
    }

    override val autoRunDatabaseCheckFlow: Flow<Boolean> = _preferences.data
        .map { it[AUTORUN_DATABASE_CHECK] ?: true }

    override suspend fun setResetDatabaseSettings(value: String?) {
        _preferences.edit {
            if (value.isNullOrBlank())
                it.safeDelete(RESET_DATABASE_SETTINGS)
            else
                it[RESET_DATABASE_SETTINGS] = value
        }
    }

    override val resetDatabaseSettingsFlow: Flow<String?> = _preferences.data
        .map { it[RESET_DATABASE_SETTINGS] }

    private companion object {
        val AUTORUN_DATABASE_CHECK = booleanPreferencesKey("autorun_database_check")
        val DATABASE_AUTO_BACKUP = booleanPreferencesKey("auto_backup")
        val DATABASE_AUTO_BACKUP_PERIOD = stringPreferencesKey("auto_backup_period")
        val DATABASE_AUTO_BACKUP_AUTH_PROVIDER = stringPreferencesKey("auto_backup_auth_provider")
        val DATABASE_AUTO_BACKUP_FAILURES = intPreferencesKey("auto_backup_failures")
        val LAST_BACKUP_DATE = stringPreferencesKey("last_backup_date")
        val RESET_DATABASE_SETTINGS = stringPreferencesKey("clear_database")

        const val DATABASE_PREFS_NAME = "DatabasePreferences"
    }
}
