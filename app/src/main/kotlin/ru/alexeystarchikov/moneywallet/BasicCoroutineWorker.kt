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
import androidx.work.Data
import androidx.work.WorkerParameters
import java.util.*

abstract class BasicCoroutineWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
            name = prefsName,
            produceMigrations = { context -> listOf(SharedPreferencesMigration(context, prefsName)) }
    )

    private val prefsName: String
        get() = this::class.java.simpleName

    protected val resultData: Data
        get() = Data.Builder()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).timeInMillis)
                .build()

    protected suspend fun notifyStatus(progress: Boolean, success: Boolean) {
        applicationContext.dataStore.edit {
            it[longPreferencesKey(LAST_EXECUTED_TIME)] = Calendar.getInstance(Locale.getDefault()).timeInMillis
            it[booleanPreferencesKey(IS_PROGRESS)] = progress
            it[booleanPreferencesKey(IS_SUCCESS)] = success
        }
    }

    protected fun getString(stringId: Int): String =
            applicationContext.getString(stringId)

    companion object {
        const val LAST_EXECUTED_TIME = "last_executed_time"
        const val IS_PROGRESS = "is_progress"
        const val IS_SUCCESS = "is_success"
    }
}
