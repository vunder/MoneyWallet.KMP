package ru.alexeystarchikov.moneywallet.services

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import java.util.*

class MapCache<Value : Any> : Cache<String, Value> {
    private val map = mutableMapOf<String, Pair<Date?, Value?>>()

    override suspend fun get(key: String): Value? =
            map[key]?.let {
//                if (it.first == null || Calendar.getInstance(Locale.getDefault()).time <= it.first)
//                    it.second
//                else
                null
            }

    override suspend fun set(key: String, value: Value, expirationDate: Date?) {
        map[key] = Pair(expirationDate, value)
    }
}
