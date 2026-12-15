package ru.alexeystarchikov.moneywallet.preferences.database.domain

import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper.Error

/**
 * Maps a restore failure to a specific, user-facing cause by inspecting the whole exception chain.
 */
object RestoreFailureClassifier {
    private val rules = listOf(
        Error.InsufficientStorage to listOf("enospc", "no space left", "sqlite_full", "disk is full"),
        Error.NoAccess to listOf("eacces", "eperm", "permission denied", "access denied", "read-only", "sqlite_readonly"),
        Error.Corrupted to listOf("malformed", "sqlite_corrupt", "not a database", "sqlite_notadb"),
    )

    fun classify(throwable: Throwable, fallback: Error = Error.Exception): Error {
        val messages = generateSequence(throwable) { it.cause }
            .take(16)
            .mapNotNull { it.message?.lowercase() }
            .toList()
        return rules.firstOrNull { (_, markers) ->
            messages.any { message -> markers.any { it in message } }
        }?.first ?: fallback
    }
}
