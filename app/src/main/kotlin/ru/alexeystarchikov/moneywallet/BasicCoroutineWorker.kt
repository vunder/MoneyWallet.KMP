package ru.alexeystarchikov.moneywallet

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import java.util.*

abstract class BasicCoroutineWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
            name = prefsName,
            produceMigrations = { context -> listOf(SharedPreferencesMigration(context, prefsName)) }
    )

    private val prefsName: String
        get() = this::class.java.simpleName

    protected suspend fun notifyStatus(progress: Boolean, success: Boolean) {
        applicationContext.dataStore.edit {
            it[longPreferencesKey(BackupWorker.LAST_EXECUTED_TIME)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
            it[booleanPreferencesKey(BackupWorker.IS_PROGRESS)] = progress
            it[booleanPreferencesKey(BackupWorker.IS_SUCCESS)] = success
        }
    }
}
