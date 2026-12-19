package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first

/** Remembers the current values of the storage. */
suspend fun DataStore<Preferences>.prepareRollback(): PreferenceRollback {
    val values = data.first()
    return PreferenceRollback { updateData { values.toPreferences() } }
}
