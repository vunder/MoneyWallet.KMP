package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.FileManager

class DataStoreFactoryImpl(
    private val fileManager: FileManager
) : DataStoreFactory {
    override fun create(storageName: String): DataStore<Preferences> =
        cache.getOrPut(
            key = storageName,
            defaultValue = {
                PreferenceDataStoreFactory.createWithPath(
                    produceFile = { fileManager.getPreferencePath(storageName).toString().toPath() }
                )
            }
        )

    private companion object {
        val cache = mutableMapOf<String, DataStore<Preferences>>()
    }
}
