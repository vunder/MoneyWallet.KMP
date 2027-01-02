package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

interface DataStoreFactory {
    fun create(storageName: String): DataStore<Preferences>

    /**
     * From now on observers of the storages receive no changes. The storages can still be read and
     * written: a new observer receives the current value, but nothing after it.
     * Only an app restart undoes this.
     */
    fun stopUpdates()
}
