package ru.alexeystarchikov.moneywallet.services

import java.util.*

interface CacheService {
    fun <T> get() : T
    fun <T> set(value: T, expirationDate: Date? = null)
}
