package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

interface DataStoreFactory {
    fun create(storageName: String): DataStore<Preferences>
}
