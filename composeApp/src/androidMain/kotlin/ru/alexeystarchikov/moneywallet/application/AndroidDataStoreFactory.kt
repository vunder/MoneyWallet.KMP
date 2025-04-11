package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import okio.Path.Companion.toPath
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory

class AndroidDataStoreFactory(private val context: Context) : DataStoreFactory {
    override fun create(storageName: String): DataStore<Preferences> {
        return PreferenceDataStoreFactory.createWithPath(
            produceFile = { context.preferencesDataStoreFile(storageName).absolutePath.toPath() }
        )
    }
}