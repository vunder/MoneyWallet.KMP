package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor
import java.io.File

class AndroidCustomReportStorageProvider(
    private val context: Context,
    private val fileManager: FileManager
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
                produceFile = {
                    File(
                        fileManager.getPreferencePath(PreferencesHelper.CUSTOM_REPORTS_CONTAINER)
                            .toString()
                    )
                }
            )
        }

    override fun get(name: String): DataStore<Preferences> = _cache.computeIfAbsent(name) {
        PreferenceDataStoreFactory.create(
            migrations = listOf(
                SharedPreferencesMigration(context, it),
                // Migrating string with list of Uuid-string to StringSet
                object : DataMigration<Preferences> {
                    private val versionKey = intPreferencesKey("internal_version")

                    private val keyNames = listOf(
                        ReportConfiguration.AccountsName,
                        ReportConfiguration.CategoriesName,
                        ReportConfiguration.ProjectsName,
                        ReportConfiguration.ReceiversName,
                        ReportConfiguration.TagsName
                    )

                    override suspend fun cleanUp() {}

                    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
                        (currentData[versionKey] ?: 0) < 1
                                && keyNames.any { key ->
                            currentData.contains(
                                stringPreferencesKey(
                                    key
                                )
                            )
                        }

                    override suspend fun migrate(currentData: Preferences): Preferences {
                        val mutableData = currentData.toMutablePreferences()
                        keyNames.forEach { keyName -> migrateKeyToStringSet(keyName, mutableData) }
                        mutableData[versionKey] = 2
                        return mutableData.toPreferences()
                    }

                    private fun migrateKeyToStringSet(
                        keyName: String,
                        preferences: MutablePreferences
                    ) {
                        val stringKey = stringPreferencesKey(keyName)
                        if (preferences.contains(stringKey)
                            && preferences.asMap()[stringKey] is String
                        ) {
                            val stringValue = preferences[stringKey]
                            if (stringValue != null) {
                                val setOfStrings = stringValue
                                    .split(",".toRegex())
                                    .toSet()
                                preferences[stringSetPreferencesKey(keyName)] = setOfStrings
                            }
                            preferences.remove(stringKey)
                        }
                    }
                }
            ),
            produceFile = { File(fileManager.getPreferencePath(name).toString()) }
        )
    }

    override fun delete(name: String) {
        context.preferencesDataStoreFile(name).delete()
    }
    // MultiProcessDataStoreFactory
}