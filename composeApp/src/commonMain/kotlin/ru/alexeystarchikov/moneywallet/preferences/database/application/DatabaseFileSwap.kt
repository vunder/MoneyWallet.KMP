package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/**
 * Replaces the [current] database file with another one, keeping the previous database aside
 * until [commit], so that [rollback] can put it back, even after the app was killed.
 *
 * SQLite sidecar files travel with their database: they may hold changes not yet written to the
 * main file, and must never be applied to another database.
 *
 * The state is kept in the files only. While the [marker] exists, the swap is not committed and:
 * - no previous main file: the current files are the previous database, complete;
 * - no current main file: the previous database is split between both places;
 * - both main files: the current files belong to the replacement.
 *
 * To keep this true, a main file moves aside before its sidecars and moves back after them, and
 * the replacement's main file is deleted after its sidecars.
 */
internal class DatabaseFileSwap(private val current: Path) {
    private val previous = Path("$current.previous")
    private val marker = Path("$current.restoring")

    /** Puts [replacement] in place of the current database. All its connections must be closed. */
    fun replaceWith(replacement: Path) {
        recover()
        SystemFileSystem.sink(marker).close()

        FILE_SUFFIXES.forEach { moveIfExists(current, previous, it) }
        SystemFileSystem.atomicMove(replacement, current)
        SIDECAR_SUFFIXES.forEach { moveIfExists(replacement, current, it) }
    }

    /** Cleans up after an earlier swap, whether it was interrupted or just left files behind. */
    fun recover() {
        rollback()
        deletePrevious()
    }

    /** True while the previous database, or a part of it, waits for [rollback]. */
    fun isInterrupted() = SystemFileSystem.exists(marker) && SystemFileSystem.exists(previous)

    /** Puts the previous database back unless the swap is committed or has never started. */
    fun rollback() {
        if (!SystemFileSystem.exists(marker))
            return
        if (SystemFileSystem.exists(previous)) {
            if (SystemFileSystem.exists(current))
                delete(current)
            FILE_SUFFIXES.reversed().forEach { moveIfExists(previous, current, it) }
        }
        SystemFileSystem.delete(marker)
    }

    /** Makes the replacement permanent: from now on [rollback] does nothing. */
    fun commit() = SystemFileSystem.delete(marker)

    /** Frees the space taken by the previous database after [commit]. */
    fun deletePrevious() = delete(previous)

    private fun moveIfExists(from: Path, to: Path, suffix: String) {
        val source = Path("$from$suffix")
        if (SystemFileSystem.exists(source))
            SystemFileSystem.atomicMove(source, Path("$to$suffix"))
    }

    private fun delete(database: Path) = FILE_SUFFIXES.reversed().forEach {
        SystemFileSystem.delete(Path("$database$it"), mustExist = false)
    }

    private companion object {
        val SIDECAR_SUFFIXES = listOf("-wal", "-shm", "-journal")
        val FILE_SUFFIXES = listOf("") + SIDECAR_SUFFIXES
    }
}
