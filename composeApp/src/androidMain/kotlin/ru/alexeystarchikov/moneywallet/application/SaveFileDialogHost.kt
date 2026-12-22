package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.domain.SavedFileKind
import ru.alexeystarchikov.moneywallet.services.TempFileSaver
import java.io.File

/**
 * Opens the system save dialog for [AndroidSaveFileDialog] from [activity].
 * Create it in `onCreate`, after `super.onCreate`: the fixed key and the saved state let a recreated
 * activity receive the result of a dialog opened by the previous one.
 */
class SaveFileDialogHost(
    activity: ComponentActivity,
    private val dialog: AndroidSaveFileDialog,
    private val saver: TempFileSaver
) : AndroidSaveFileDialog.Host, DefaultLifecycleObserver {
    private var pending: PendingSave? =
        activity.savedStateRegistry.consumeRestoredStateForKey(KEY)?.toPendingSave()

    private val launcher =
        activity.activityResultRegistry.register(KEY, activity, CreateDocument, ::onResult)

    init {
        activity.savedStateRegistry.registerSavedStateProvider(KEY) {
            pending?.toBundle() ?: Bundle()
        }
        activity.lifecycle.addObserver(this)
    }

    override fun onResume(owner: LifecycleOwner) = dialog.attach(this)

    override fun onPause(owner: LifecycleOwner) = dialog.detach(this)

    override fun open(pending: PendingSave) {
        launcher.launch(pending.file.name)
        this.pending = pending
    }

    private fun onResult(target: Uri?) {
        val finished = pending ?: return
        pending = null
        // Not the activity's scope: the activity may be recreated again while the file is written
        CoroutineScope(Dispatchers.Main).launch {
            dialog.onResult(finished, target?.toString(), saver)
        }
    }

    /** [ActivityResultContracts.CreateDocument] with the MIME type taken from the file name. */
    private object CreateDocument : ActivityResultContract<String, Uri?>() {
        override fun createIntent(context: Context, input: String): Intent {
            val mimeType = MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(input.substringAfterLast('.').lowercase())
                ?: "application/octet-stream"
            return ActivityResultContracts.CreateDocument(mimeType)
                .createIntent(context, input)
                .addCategory(Intent.CATEGORY_OPENABLE)
        }

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            ActivityResultContracts.CreateDocument("*/*").parseResult(resultCode, intent)
    }

    private companion object {
        const val KEY = "save_file_dialog"
        const val FILE = "file"
        const val KIND = "kind"

        fun PendingSave.toBundle() = Bundle().apply {
            putString(FILE, file.toString())
            putString(KIND, kind.name)
        }

        fun Bundle.toPendingSave(): PendingSave? {
            val file = getString(FILE) ?: return null
            val kind = SavedFileKind.entries.find { it.name == getString(KIND) } ?: return null
            return PendingSave(Path(file), kind)
        }
    }
}

/** Writes a copy of [source] to the document [target] created by the system save dialog. */
suspend fun writeToDocument(context: Context, source: Path, target: String) {
    withContext(Dispatchers.IO) {
        // The source first: if it is missing, a file chosen for overwriting must stay untouched
        File(source.toString()).inputStream().use { input ->
            // "t": the user may have chosen to overwrite a longer file
            val output = context.contentResolver.openOutputStream(target.toUri(), "wt")
                ?: throw IOException("Can't open the chosen file")
            output.use { input.copyTo(it) }
        }
    }
}
