package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first

/** Remembers the current values; the returned function writes them back. */
suspend fun DataStore<Preferences>.snapshot(): suspend () -> Unit {
    val values = data.first()
    return { updateData { values.toPreferences() } }
}
