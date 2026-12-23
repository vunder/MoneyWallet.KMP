package ru.alexeystarchikov.moneywallet.services

import kotlinx.coroutines.CancellationException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SaveFileDialog
import ru.alexeystarchikov.moneywallet.domain.SavedFileKind
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent

/** Hands a temporary file over to the user through the save dialog. */
class TempFileSaver(
    private val dialog: SaveFileDialog,
    private val databasePreferences: DatabasePreferenceAccessor,
    private val timeService: TimeService,
    private val crashLogger: CrashLogger,
    private val showError: (String) -> Unit = {
        GlobalBus.post(ToastMessageEvent(it, ToastMessageEvent.ToastDurationType.SHORT))
    }
) {
    /**
     * Saves a copy of [tempFile] where the user chooses and deletes [tempFile] whatever the outcome.
     * Returns true only if the copy was saved; a failure is logged and shown to the user.
     * A saved [SavedFileKind.Backup] updates the last backup date.
     */
    suspend fun save(tempFile: Path, kind: SavedFileKind): Boolean =
        finish(tempFile, kind) { dialog.saveCopy(tempFile, kind) }

    /** Same as [save] for a dialog opened earlier, e.g. before the app was killed. */
    suspend fun finish(
        tempFile: Path,
        kind: SavedFileKind,
        saveCopy: suspend () -> Boolean
    ): Boolean {
        val saved = try {
            saveCopy()
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Throwable) {
            crashLogger.logError(ex, "TempFileSaver.save")
            showError(errorTitle(kind) + "\n" + (ex.message ?: ""))
            false
        } finally {
            deleteTempFile(tempFile)
        }
        if (saved && kind == SavedFileKind.Backup) updateLastBackupDate()
        return saved
    }

    private suspend fun updateLastBackupDate() {
        try {
            databasePreferences.setLastBackupDate(timeService.getLocalDateTime())
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            crashLogger.logError(ex, "TempFileSaver.updateLastBackupDate")
        }
    }

    private fun errorTitle(kind: SavedFileKind) = when (kind) {
        SavedFileKind.Backup -> "Error saving backup"
        SavedFileKind.Export -> "Error saving file"
    }

    private fun deleteTempFile(tempFile: Path) {
        try {
            SystemFileSystem.delete(tempFile, mustExist = false)
        } catch (ex: Throwable) {
            crashLogger.logError(ex, "TempFileSaver.deleteTempFile")
        }
    }
}
