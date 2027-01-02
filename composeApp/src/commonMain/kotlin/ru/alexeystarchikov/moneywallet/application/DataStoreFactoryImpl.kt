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
                updates.stoppable(
                    PreferenceDataStoreFactory.createWithPath(
                        produceFile = { fileManager.getPreferencePath(storageName).toString().toPath() }
                    )
                )
            }
        )

    override fun stopUpdates() = updates.stop()

    private companion object {
        // Shared, as the app creates many instances of the factory
        val cache = mutableMapOf<String, DataStore<Preferences>>()
        val updates = PreferenceUpdates()
    }
}
