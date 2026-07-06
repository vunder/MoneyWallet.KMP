package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

interface CustomReportStorageProvider {
    fun get(): DataStore<Preferences>
    fun get(name: String): DataStore<Preferences>
    fun delete(name: String)
}