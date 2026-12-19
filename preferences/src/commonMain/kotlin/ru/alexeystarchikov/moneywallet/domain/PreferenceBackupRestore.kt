package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.models.Option

interface PreferenceBackupRestore {
    suspend fun backup(): List<Option>
    suspend fun restore(options: List<Option>)

    /** Remembers the current values of every storage [restore] may change. */
    suspend fun prepareRollback(): List<PreferenceRollback>
}
