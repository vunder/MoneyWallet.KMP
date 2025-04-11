package ru.alexeystarchikov.moneywallet.preferences.database.application

import android.content.Context
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager
import java.io.File

class AndroidFileManager(private val context: Context) : FileManager {
    override fun getExportsFolder(): Path =
        Path(File(context.filesDir, "exports").absolutePath)

    override fun getBackupsFolder(): Path =
        Path(File(context.filesDir, "backups").absolutePath)

    override fun getDatabasePath(name: String): Path =
        Path(context.getDatabasePath(name).absolutePath)
}