package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Desktop update channel: Release (default) or Beta. */
class UpdateChannelPreference(dataStoreFactory: DataStoreFactory) {
    private val prefs = dataStoreFactory.create("UpdatePreferences")
    val betaFlow: Flow<Boolean> = prefs.data.map { it[BETA] ?: false }
    suspend fun setBeta(value: Boolean) {
        prefs.edit { it[BETA] = value }
    }

    private companion object {
        val BETA = booleanPreferencesKey("beta_channel")
    }
}
