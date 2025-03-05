package ru.alexeystarchikov.moneywallet.domain

interface SharedPreferenceLoader {
    suspend fun load()
}