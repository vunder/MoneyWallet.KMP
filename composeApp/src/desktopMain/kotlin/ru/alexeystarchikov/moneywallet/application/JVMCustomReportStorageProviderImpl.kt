package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.json.Json
import okio.Path.Companion.toPath
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor
import java.io.File

class JVMCustomReportStorageProvider(
    private val fileManager: FileManager
) : CustomReportStorageProvider {
    private val _cache = mutableMapOf<String, DataStore<Preferences>>()

    override fun get(): DataStore<Preferences> =
        _cache.getOrPut(PreferencesHelper.CUSTOM_REPORTS_CONTAINER) {
            PreferenceDataStoreFactory.createWithPath(
                migrations = listOf(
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
                produceFile = {
                    fileManager.getPreferencePath(PreferencesHelper.CUSTOM_REPORTS_CONTAINER)
                        .toString()
                        .toPath()
                }
            )
        }

    override fun get(name: String): DataStore<Preferences> = _cache.getOrPut(name) {
        PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                fileManager.getPreferencePath(name)
                    .toString()
                    .toPath()
            }
        )
    }

    override fun delete(name: String) {
        File(fileManager.getPreferencePath(name).toString()).delete()
    }
    // MultiProcessDataStoreFactory
}