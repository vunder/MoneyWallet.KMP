package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.coroutines.delay
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.domain.FileManager
import kotlin.time.Duration.Companion.milliseconds

private const val MAX_ATTEMPTS = 10
private val RETRY_DELAY = 200.milliseconds

/**
 * Puts the previous database back if the last restore was interrupted, e.g. the app was killed.
 * Must run at startup before anything opens the database, and never while a restore is running.
 *
 * Throws if the previous database cannot be put back, even after waiting for a possible file lock.
 * The database must not be opened then: whatever the user enters would be lost by a later recovery.
 */
suspend fun recoverInterruptedRestore(fileManager: FileManager, crashLogger: CrashLogger) {
    val swap = DatabaseFileSwap(fileManager.getDatabasePath("moneywallet.sqlite"))
    repeat(MAX_ATTEMPTS) { attempt ->
        try {
            return swap.recover()
        } catch (err: Exception) {
            if (!swap.isInterrupted())
                return crashLogger.logError(err, "recoverInterruptedRestore cleanup")
            if (attempt == MAX_ATTEMPTS - 1) {
                crashLogger.logError(err, "recoverInterruptedRestore")
                throw err
            }
        }
        delay(RETRY_DELAY)
    }
}
