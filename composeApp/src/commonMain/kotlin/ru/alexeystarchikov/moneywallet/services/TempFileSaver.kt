package ru.alexeystarchikov.moneywallet.services

import kotlinx.coroutines.CancellationException
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.domain.SaveFileDialog
import ru.alexeystarchikov.moneywallet.domain.ToastMessageEvent

/** Hands a temporary file over to the user through the save dialog. */
class TempFileSaver(
    private val dialog: SaveFileDialog,
    private val crashLogger: CrashLogger,
    private val showError: (String) -> Unit = {
        GlobalBus.post(ToastMessageEvent(it, ToastMessageEvent.ToastDurationType.SHORT))
    }
) {
    /**
     * Saves a copy of [tempFile] where the user chooses and deletes [tempFile] whatever the outcome.
     * Returns true only if the copy was saved; a failure is logged and shown with [errorTitle].
     */
    suspend fun save(tempFile: Path, errorTitle: String): Boolean {
        try {
            return dialog.saveCopy(tempFile)
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Throwable) {
            crashLogger.logError(ex, "TempFileSaver.save")
            showError(errorTitle + "\n" + (ex.message ?: ""))
            return false
        } finally {
            deleteTempFile(tempFile)
        }
    }

    private fun deleteTempFile(tempFile: Path) {
        try {
            SystemFileSystem.delete(tempFile, mustExist = false)
        } catch (ex: Throwable) {
            crashLogger.logError(ex, "TempFileSaver.deleteTempFile")
        }
    }
}
