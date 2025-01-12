package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor

class CustomReportStorageProviderImpl(
    private val context: Context
) : CustomReportStorageProvider {
    private val _cache = mutableMapOf<String, DataStore<Preferences>>()

    override fun get(): DataStore<Preferences> =
        _cache.computeIfAbsent(PreferencesHelper.CUSTOM_REPORTS_CONTAINER) {
            PreferenceDataStoreFactory.create(
                migrations = listOf(
                    SharedPreferencesMigration(context, it),
                    object : DataMigration<Preferences> {
                        override suspend fun cleanUp() {}

                        override suspend fun migrate(currentData: Preferences): Preferences {
                            val count = currentData[intPreferencesKey("Count")] ?: 0
                            val configs = (0..<count).map { i ->
                                ReportDescriptor(
                                    type = ReportClassType.valueOf(
                                        currentData[stringPreferencesKey("Type$i")] ?: ""
                                    ),
                                    config = currentData[stringPreferencesKey("ConfigName$i")]
                                        ?: "",
                                    name = currentData[stringPreferencesKey("Name$i")] ?: "",
                                    description = currentData[stringPreferencesKey("Description$i")]
                                        ?: "",
                                    order = i
                                )
                            }
                            val mutableData = currentData.toMutablePreferences()
                            mutableData.clear()
                            configs.forEach { config ->
                                mutableData[stringPreferencesKey("${config.type}_${config.config}")] =
                                    Json.encodeToString(config)
                            }
                            return mutableData.toPreferences()
                        }

                        override suspend fun shouldMigrate(currentData: Preferences): Boolean =
                            currentData.contains(intPreferencesKey("Count"))
                    }
                ),
                produceFile = { context.preferencesDataStoreFile(it) }
            )
        }

    override fun get(name: String): DataStore<Preferences> {
        checkRemoved()

        return _cache.computeIfAbsent(name) {
            PreferenceDataStoreFactory.create(
                migrations = listOf(SharedPreferencesMigration(context, it)),
                produceFile = { context.preferencesDataStoreFile(it) }
            )
        }
        // MultiProcessDataStoreFactory
    }

    private fun checkRemoved() {
        val itemsToRemove = _cache
            .filter {
                val file = context.preferencesDataStoreFile(it.key)
                !file.exists()
            }
            .map { it.key }
        itemsToRemove.forEach { _cache.remove(it) }
    }
}