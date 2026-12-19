package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * Replaces the [current] database file with another one, keeping the previous database aside
 * until [commit], so that [rollback] can put it back.
 *
 * SQLite sidecar files travel with their database: they may hold changes not yet written to the
 * main file, and must never be applied to another database.
 */
internal class DatabaseFileSwap(private val current: Path) {
    private val previous = Path("$current.previous")
    private val movedAside = mutableListOf<String>()
    private var isPreviousAside = false

    /** Puts [replacement] in place of the current database. All its connections must be closed. */
    fun replaceWith(replacement: Path) {
        // Leftovers of an interrupted restore, unless they are the only copy of the database
        if (SystemFileSystem.exists(current))
            delete(previous)
        FILE_SUFFIXES.forEach { suffix ->
            if (moveIfExists(current, previous, suffix))
                movedAside += suffix
        }
        isPreviousAside = true

        SystemFileSystem.atomicMove(replacement, current)
        SIDECAR_SUFFIXES.forEach { moveIfExists(replacement, current, it) }
    }

    /** Puts the previous database back. Safe to call whatever step [replaceWith] failed at. */
    fun rollback() {
        // Until everything is moved aside, the files in place still belong to the previous database
        if (isPreviousAside)
            delete(current)
        movedAside.forEach { moveIfExists(previous, current, it) }
        movedAside.clear()
        isPreviousAside = false
    }

    /** Drops the previous database. */
    fun commit() = delete(previous)

    private fun moveIfExists(from: Path, to: Path, suffix: String): Boolean {
        val source = Path("$from$suffix")
        if (!SystemFileSystem.exists(source))
            return false
        SystemFileSystem.atomicMove(source, Path("$to$suffix"))
        return true
    }

    private fun delete(database: Path) = FILE_SUFFIXES.forEach {
        SystemFileSystem.delete(Path("$database$it"), mustExist = false)
    }

    private companion object {
        val SIDECAR_SUFFIXES = listOf("-wal", "-shm", "-journal")
        val FILE_SUFFIXES = listOf("") + SIDECAR_SUFFIXES
    }
}
