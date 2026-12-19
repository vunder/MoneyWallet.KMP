package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.models.Option

interface PreferenceBackupRestore {
    suspend fun backup(): List<Option>
    suspend fun restore(options: List<Option>)

    /** Remembers everything [restore] may change; the returned function puts it back. */
    suspend fun snapshot(): suspend () -> Unit
}
