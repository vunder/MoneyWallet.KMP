package ru.alexeystarchikov.moneywallet.preferences.database.application

import ru.alexeystarchikov.moneywallet.IOSCrashLogger
import ru.alexeystarchikov.moneywallet.application.IOSFileManager

private val recovery by lazy { recoverInterruptedRestore(IOSFileManager(), IOSCrashLogger()) }

/**
 * Runs [recoverInterruptedRestore] once per process. Background tasks open the database without
 * the UI being started, but may also run next to it, when a restore can be in progress.
 */
fun ensureInterruptedRestoreRecovered() = recovery
