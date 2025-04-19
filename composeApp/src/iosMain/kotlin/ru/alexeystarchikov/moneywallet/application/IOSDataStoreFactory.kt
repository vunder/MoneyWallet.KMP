package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath
import ru.alexeystarchikov.moneywallet.documentDirectory
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory

class IOSDataStoreFactory : DataStoreFactory {
    override fun create(storageName: String): DataStore<Preferences> {
        return PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                (documentDirectory() + "/$storageName.preferences_pb").toPath()
            }
        )
    }
}