package ru.alexeystarchikov.moneywallet.currencies.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import ru.alexeystarchikov.moneywallet.currencies.domain.Cache
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import kotlin.time.Clock

class StoreCache(
    storageFactory: DataStoreFactory,
    storeName: String
) : Cache<String, String> {
    private val dataStore: DataStore<Preferences> = storageFactory.create(storeName)

    override suspend fun get(key: String): String? {
        val preferences = dataStore.data.first()
        val dateKey = "$key date"
        if (!preferences.contains(longPreferencesKey(dateKey))
            || preferences[longPreferencesKey(dateKey)]!! >= Clock.System.now()
                .toEpochMilliseconds()
        ) {
            preferences[stringPreferencesKey(key)]?.let {
                return it
            } ?: return null
        } else {
            return null
        }
    }

    override suspend fun set(key: String, value: String, expirationDate: LocalDateTime?) {
        dataStore.edit {
            it[stringPreferencesKey(key)] = value
            expirationDate?.let { time ->
                it[longPreferencesKey("$key date")] =
                    time.toInstant(TimeZone.Companion.currentSystemDefault()).toEpochMilliseconds()
            } ?: run {
                if (it.contains(longPreferencesKey("$key date")))
                    it.remove(longPreferencesKey("$key date"))
            }
        }
    }
}
