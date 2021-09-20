package ru.alexeystarchikov.moneywallet.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.domain.WorkerStorageRepository
import java.util.*

class DataPreferencesWorkerStorageRepository : WorkerStorageRepository {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = "WorkersStorage"
    )

    override suspend fun setStatus(
        context: Context,
        storageName: String,
        progress: Boolean,
        success: Boolean
    ) {
        context.dataStore.edit {
            it[lastExecutedTimeKey(storageName)] =
                Calendar.getInstance(Locale.getDefault()).timeInMillis
            it[isProgressKey(storageName)] = progress
            it[isSuccessKey(storageName)] = success
        }
    }

    override suspend fun getResults(
        context: Context,
        storageName: String
    ): Triple<Long, Boolean, Boolean> {
        val preferences = context.dataStore.data.first()
        return Triple(
            preferences[lastExecutedTimeKey(storageName)] ?: -1,
            preferences[isProgressKey(storageName)] ?: false,
            preferences[isSuccessKey(storageName)] ?: false
        )
    }

    private fun lastExecutedTimeKey(storageName: String) =
        longPreferencesKey(getFullKey(storageName, WorkerStorageRepository.LAST_EXECUTED_TIME))

    private fun isProgressKey(storageName: String) =
        booleanPreferencesKey(getFullKey(storageName, WorkerStorageRepository.IS_PROGRESS))

    private fun isSuccessKey(storageName: String) =
        booleanPreferencesKey(getFullKey(storageName, WorkerStorageRepository.IS_SUCCESS))

    private fun getFullKey(storageName: String, propertyName: String) =
        "${storageName}_${propertyName}"
}
