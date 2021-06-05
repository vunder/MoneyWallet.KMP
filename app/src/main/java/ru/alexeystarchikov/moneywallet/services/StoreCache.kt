package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.*
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import java.util.*

class StoreCache(private val context: Context, storeName: String) : Cache<String, String> {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = storeName)

    @InternalCoroutinesApi
    override suspend fun get(key: String): String? {
        val channel = Channel<String>()
        GlobalScope.launch(Dispatchers.IO) {
            context.dataStore.data
                    .collect {
                        val dateKey = "$key date"
                        if (!it.contains(longPreferencesKey(dateKey)) || it[longPreferencesKey(dateKey)]!! >= Calendar.getInstance(Locale.getDefault()).time.time) {
                            it[stringPreferencesKey(key)]?.let {
                                channel.send(it)
                            } ?: channel.close()
                        } else {
                            channel.close()
                        }
                        this.cancel()
                    }
        }

        val v = channel.receiveOrClosed()
        return if (!v.isClosed) v.value else null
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
