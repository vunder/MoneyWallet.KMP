package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import java.io.File

class JVMDataStoreFactory : DataStoreFactory {
    override fun create(storageName: String): DataStore<Preferences> {
        val userDir = File(System.getProperty("user.dir"))
        val file = File(File(userDir, "preferences"), "$storageName.preferences_pb")
        return PreferenceDataStoreFactory.createWithPath(
            produceFile = { file.absolutePath.toPath() }
        )
    }
}