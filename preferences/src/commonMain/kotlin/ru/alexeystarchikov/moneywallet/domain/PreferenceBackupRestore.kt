package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.models.Option

interface PreferenceBackupRestore {
    suspend fun backup(): List<Option>
    suspend fun restore(options: List<Option>)
}
