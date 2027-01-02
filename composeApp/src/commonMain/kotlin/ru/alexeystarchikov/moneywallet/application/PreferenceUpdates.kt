package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.concurrent.Volatile

/** Delivers changes of storages to their observers until [stop]. */
class PreferenceUpdates {
    @Volatile
    private var isStopped = false

    fun stop() {
        isStopped = true
    }

    fun stoppable(storage: DataStore<Preferences>): DataStore<Preferences> =
        object : DataStore<Preferences> by storage {
            override val data: Flow<Preferences> = flow {
                var isFirst = true
                storage.data.collect {
                    if (!isFirst && isStopped)
                        awaitCancellation()
                    isFirst = false
                    emit(it)
                }
            }
        }
}
