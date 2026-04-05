package ru.alexeystarchikov.moneywallet.currencies.domain

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.datetime.LocalDateTime

interface Cache<Key, Value> {
    suspend fun get(key: Key): Value?
    suspend fun set(key: Key, value: Value, expirationDate: LocalDateTime? = null)

    /**
     * dateFunc defines expiration date for current cache when there is cache-missing and getting values from the internal cache
     */
    fun compose(b: Cache<Key, Value>, dateFunc: (() -> LocalDateTime)? = null): Cache<Key, Value> =
            object : Cache<Key, Value> {
                override suspend fun get(key: Key): Value? {
                    return this@Cache.get(key) ?: let {
                        b.get(key)?.apply {
                            this@Cache.set(key, this, dateFunc?.invoke())
                        }
                    }
                }

                override suspend fun set(key: Key, value: Value, expirationDate: LocalDateTime?) {
                    this@Cache.set(key, value, expirationDate)
                    b.set(key, value, expirationDate)
//                    listOf(this@Cache.setAsync(key, value, expirationDate),
//                        b.setAsync(key, value, expirationDate)).forEach { it.await() }
                }
            }

    fun reuseInflight(scope: CoroutineScope): Cache<Key, Value> =
            object : Cache<Key, Value> {
                private val map = mutableMapOf<Key, Deferred<Value?>>()

                override suspend fun get(key: Key): Value? {
                    var f = map[key]
                    if (f == null) {
                        f = scope.async {
                            try {
                                return@async this@Cache.get(key)
                            } finally {
                                map.remove(key)
                            }
                        }
                        map[key] = f
                    }
                    return f.await()
                }

                override suspend fun set(key: Key, value: Value, expirationDate: LocalDateTime?) =
                    this@Cache.set(key, value, expirationDate)
            }

    fun <MappedValue : Any> valueTransform(transform: (Value) -> MappedValue, inverseTransform: (MappedValue) -> Value): Cache<Key, MappedValue> {
        return object : Cache<Key, MappedValue> {
            override suspend fun get(key: Key): MappedValue? {
                return this@Cache.get(key)?.let(transform)
            }

            override suspend fun set(key: Key, value: MappedValue, expirationDate: LocalDateTime?) {
                return this@Cache.set(key, inverseTransform(value), expirationDate)
            }
        }
    }

    fun <MappedValue : Any> valueTransform(transform: TwoWayTransform<Value, MappedValue>): Cache<Key, MappedValue> =
            valueTransform(transform::transform, transform::inverseTransform)
}
