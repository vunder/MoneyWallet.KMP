package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.*
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.util.*

class StoreCache(
    private val context: Context,
    storeName: String
) : Cache<String, String> {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = storeName)

    @InternalCoroutinesApi
    override suspend fun get(key: String): String? {
        val preferences = context.dataStore.data.first()
        val dateKey = "$key date"
        if (!preferences.contains(longPreferencesKey(dateKey)) ||
            preferences[longPreferencesKey(dateKey)]!! >= Calendar.getInstance(Locale.getDefault()).time.time
        ) {
            preferences[stringPreferencesKey(key)]?.let {
                return it
            } ?: return null
        } else {
            return null
        }
    }

    override suspend fun set(key: String, value: String, expirationDate: Date?) {
        context.dataStore.edit {
            it[stringPreferencesKey(key)] = value
            expirationDate?.time?.let { time ->
                it[longPreferencesKey("$key date")] = time
            } ?: run {
                if (it.contains(longPreferencesKey("$key date")))
                    it.remove(longPreferencesKey("$key date"))
            }
        }
    }
}
