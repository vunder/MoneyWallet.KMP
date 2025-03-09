package ru.alexeystarchikov.moneywallet.helpers

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences

fun <T> MutablePreferences.safeDelete(key: Preferences.Key<T>) {
    if (contains(key))
        remove(key)
}
