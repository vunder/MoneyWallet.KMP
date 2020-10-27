package ru.alexeystarchikov.moneywallet.Services

import kotlinx.coroutines.Deferred
import java.util.*

interface Cache<Key: Any, Value: Any> {
    fun getAsync(key: Key): Deferred<Value?>
    fun setAsync(key: Key, value: Value, expirationDate: Date? = null): Deferred<Unit>
}
