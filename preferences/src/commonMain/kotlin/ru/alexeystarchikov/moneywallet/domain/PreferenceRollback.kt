package ru.alexeystarchikov.moneywallet.domain

/** Puts one preference storage back to its remembered values. */
fun interface PreferenceRollback {
    suspend fun rollback()
}
