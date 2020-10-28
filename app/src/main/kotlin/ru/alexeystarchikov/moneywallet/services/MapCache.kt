package ru.alexeystarchikov.moneywallet.services

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import java.util.*

class MapCache<Value : Any> : Cache<String, Value> {
    private val map = mutableMapOf<String, Pair<Date?, Value?>>()

    override fun getAsync(key: String): Deferred<Value?> =
        GlobalScope.async {
            return@async map[key]?.let {
                if (it.first == null || Calendar.getInstance().time <= it.first)
                    it.second
                else
                    null
            }
        }

    override fun setAsync(key: String, value: Value, expirationDate: Date?): Deferred<Unit> =
        GlobalScope.async {
            map[key] = Pair(expirationDate, value)
        }
}
