package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.json.Json
import okio.Path.Companion.toPath
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor

@OptIn(ExperimentalForeignApi::class)
class IOSCustomReportStorageProvider : CustomReportStorageProvider {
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
                    val documentDirectory: NSURL? = NSFileManager.defaultManager.URLForDirectory(
                        directory = NSDocumentDirectory,
                        inDomain = NSUserDomainMask,
                        appropriateForURL = null,
                        create = false,
                        error = null,
                    )
                    (requireNotNull(documentDirectory).path + "/${PreferencesHelper.CUSTOM_REPORTS_CONTAINER}").toPath()
                }
            )
        }

    override fun get(name: String): DataStore<Preferences> = _cache.getOrPut(name) {
        PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                val documentDirectory: NSURL? = NSFileManager.defaultManager.URLForDirectory(
                    directory = NSDocumentDirectory,
                    inDomain = NSUserDomainMask,
                    appropriateForURL = null,
                    create = false,
                    error = null,
                )
                (requireNotNull(documentDirectory).path + "/$name").toPath()
            }
        )
    }

    override fun delete(name: String) {
        SystemFileSystem.delete(Path(name.toPath().toString()))
    }
    // MultiProcessDataStoreFactory
}