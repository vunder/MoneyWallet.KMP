package ru.alexeystarchikov.moneywallet.services

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.util.*

interface Cache<Key, Value> {
    fun getAsync(key: Key): Deferred<Value?>
    fun setAsync(key: Key, value: Value, expirationDate: Date? = null): Deferred<Unit>

    /**
     * dateFunc defines expiration date for current cache when there is cache-missing and getting values from the internal cache
     */
    fun compose(b: Cache<Key, Value>, dateFunc: (() -> Date)? = null): Cache<Key, Value> =
        object : Cache<Key, Value> {
            override fun getAsync(key: Key): Deferred<Value?> {
                return GlobalScope.async {
                    this@Cache.getAsync(key).await() ?: let {
                        b.getAsync(key).await()?.apply {
                            this@Cache.setAsync(key, this, dateFunc?.invoke()).await()
                        }
                    }
                }
            }

            override fun setAsync(key: Key, value: Value, expirationDate: Date?): Deferred<Unit> {
                return GlobalScope.async {
                    listOf(this@Cache.setAsync(key, value, expirationDate),
                        b.setAsync(key, value, expirationDate)).forEach { it.await() }
                }
            }
        }

    fun reuseInflight(): Cache<Key, Value> =
        object : Cache<Key, Value> {
            private val map = mutableMapOf<Key, Deferred<Value?>>()

            override fun getAsync(key: Key): Deferred<Value?> {
                return map[key] ?: this@Cache.getAsync(key).apply {
                    map[key] = this
                    GlobalScope.launch {
                        join()
                        @Suppress("DeferredResultUnused")
                        map.remove(key)
                    }
                }
            }

            override fun setAsync(key: Key, value: Value, expirationDate: Date?): Deferred<Unit> = this@Cache.setAsync(key, value, expirationDate)
        }

    fun <MappedValue : Any> valueTransform(transform: (Value) -> MappedValue, inverseTransform: (MappedValue) -> Value): Cache<Key, MappedValue> {
        return object : Cache<Key, MappedValue> {
            override fun getAsync(key: Key): Deferred<MappedValue?> {
                return GlobalScope.async {
                    return@async this@Cache.getAsync(key).await()?.let(transform)
                }
            }

            override fun setAsync(key: Key, value: MappedValue, expirationDate: Date?): Deferred<Unit> {
                return this@Cache.setAsync(key, inverseTransform(value), expirationDate)
            }
        }
    }

    fun <MappedValue : Any> valueTransform(transform: TwoWayTransform<Value, MappedValue>): Cache<Key, MappedValue> =
        valueTransform(transform::transform, transform::inverseTransform)
}
