package ru.alexeystarchikov.moneywallet.preferences.database.application

import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.domain.FileManager

/**
 * Puts the previous database back if the last restore was interrupted, e.g. the app was killed.
 * Must run at startup before anything opens the database, and never while a restore is running.
 */
fun recoverInterruptedRestore(fileManager: FileManager, crashLogger: CrashLogger) {
    try {
        val swap = DatabaseFileSwap(fileManager.getDatabasePath("moneywallet.sqlite"))
        swap.rollback()
        swap.deletePrevious()
    } catch (err: Exception) {
        // The files stay as they are, so the next startup tries again
        crashLogger.logError(err, "recoverInterruptedRestore")
    }
}
