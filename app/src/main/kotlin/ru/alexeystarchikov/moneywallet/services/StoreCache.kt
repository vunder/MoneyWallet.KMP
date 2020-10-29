package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import androidx.datastore.DataStore
import androidx.datastore.preferences.*
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.*

class StoreCache(private val context: Context, storeName: String) : Cache<String, String> {
    private val dataStore: DataStore<Preferences> by lazy {
        context.createDataStore(name = storeName)
    }

    override fun getAsync(key: String): Deferred<String?> {
        val channel = Channel<String?>()
        GlobalScope.launch {
            dataStore.data
                .collect {
                    val dateKey = "$key date"
                    if (!it.contains(preferencesKey<Long>(dateKey)) || it[preferencesKey<Long>(dateKey)]!! <= Calendar.getInstance().time.time)
                        channel.send(it[preferencesKey<String>(key)])
                    else
                        channel.send(null)
                }
        }
        return GlobalScope.async {
            try {
                return@async channel.receive()
            } finally {
                //channel.close()
            }
        }
    }

    override fun setAsync(key: String, value: String, expirationDate: Date?): Deferred<Unit> {
        return GlobalScope.async {
            dataStore.edit {
                it[preferencesKey<String>(key)] = value
                expirationDate?.time?.let { time ->
                    it[preferencesKey<Long>("$key date")] = time
                } ?: run {
                    if (it.contains(preferencesKey<Long>("$key date")))
                        it.remove(preferencesKey<Long>("$key date"))
                }
            }
        }
    }
}
