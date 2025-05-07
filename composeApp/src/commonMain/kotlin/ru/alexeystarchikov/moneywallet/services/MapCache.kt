package ru.alexeystarchikov.moneywallet.services

import kotlinx.datetime.LocalDateTime

class MapCache<Value : Any> : Cache<String, Value> {
    private val map = mutableMapOf<String, Pair<LocalDateTime?, Value?>>()

    override suspend fun get(key: String): Value? =
            map[key]?.let {
//                if (it.first == null || Calendar.getInstance(Locale.getDefault()).time <= it.first)
//                    it.second
//                else
                null
            }

    override suspend fun set(key: String, value: Value, expirationDate: LocalDateTime?) {
        map[key] = Pair(expirationDate, value)
    }
}
