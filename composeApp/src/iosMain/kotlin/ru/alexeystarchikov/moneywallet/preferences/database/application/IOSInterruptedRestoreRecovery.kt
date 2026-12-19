package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.IOSCrashLogger
import ru.alexeystarchikov.moneywallet.application.IOSFileManager

private val recovery by lazy {
    runBlocking { recoverInterruptedRestore(IOSFileManager(), IOSCrashLogger()) }
}

/**
 * Runs [recoverInterruptedRestore] once per process, or again if it has failed. Background tasks open the database without
 * the UI being started, but may also run next to it, when a restore can be in progress.
 */
fun ensureInterruptedRestoreRecovered() = recovery
