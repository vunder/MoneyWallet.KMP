package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.domain.SaveFileDialog
import ru.alexeystarchikov.moneywallet.domain.SavedFileKind
import ru.alexeystarchikov.moneywallet.services.TempFileSaver

/** What is needed to finish a save after the app was killed with the dialog open. */
data class PendingSave(val file: Path, val kind: SavedFileKind)

/**
 * Save dialog whose result survives the recreation of the activity that opened it.
 * The dialog itself is opened by the resumed activity, see [SaveFileDialogHost].
 */
class AndroidSaveFileDialog(
    private val writeCopy: suspend (source: Path, target: String) -> Unit
) : SaveFileDialog {
    fun interface Host {
        fun open(pending: PendingSave)
    }

    private val host = MutableStateFlow<Host?>(null)

    // Main thread only
    private val waiting = mutableMapOf<Path, CompletableDeferred<String?>>()

    override suspend fun saveCopy(source: Path, kind: SavedFileKind): Boolean {
        val target = withContext(Dispatchers.Main) {
            val result = CompletableDeferred<String?>()
            waiting[source] = result
            try {
                openDialog(PendingSave(source, kind))
                result.await()
            } finally {
                waiting.remove(source)
            }
        } ?: return false
        writeCopy(source, target)
        return true
    }

    /** A host opens one dialog per attach, i.e. per resume: it can keep only one pending save. */
    private suspend fun openDialog(pending: PendingSave) {
        while (true) {
            val current = host.filterNotNull().first()
            if (!host.compareAndSet(current, null)) continue
            try {
                current.open(pending)
            } catch (ex: Throwable) {
                // No dialog was opened, so the activity stays resumed and can open another one
                host.compareAndSet(null, current)
                throw ex
            }
            return
        }
    }

    fun attach(host: Host) {
        this.host.value = host
    }

    fun detach(host: Host) {
        this.host.compareAndSet(host, null)
    }

    /**
     * Takes the place chosen by the user, null if cancelled. Call on the main thread.
     * If the app was killed meanwhile and nobody waits for the result, finishes the save here.
     */
    suspend fun onResult(pending: PendingSave, target: String?, saver: TempFileSaver) {
        val waiter = waiting.remove(pending.file)
        if (waiter != null) {
            waiter.complete(target)
            return
        }
        saver.finish(pending.file, pending.kind) {
            if (target != null) writeCopy(pending.file, target)
            target != null
        }
    }
}
