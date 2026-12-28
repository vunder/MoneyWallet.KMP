package ru.alexeystarchikov.moneywallet

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Migrations being run now; several databases may migrate at the same time. */
object DatabaseMigrations {
    private val _running = MutableStateFlow<List<String>>(emptyList())
    val running: StateFlow<List<String>> = _running.asStateFlow()

    /** Keeps [version] in [running] until [migrate] ends, also when it fails. */
    internal suspend fun track(version: String, migrate: suspend () -> Unit) {
        _running.update { it + version }
        try {
            migrate()
        } finally {
            _running.update { it - version }
        }
    }
}
