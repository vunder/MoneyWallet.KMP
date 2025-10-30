package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import java.io.File

class AndroidFileManager(private val context: Context) : FileManager {
    override fun getExportsFolder(): Path =
        Path(context.filesDir.absolutePath, "exports")

    override fun getBackupsFolder(): Path =
        Path(context.filesDir.absolutePath, "backups")

    override fun getImagesFolder(): Path =
        Path(context.filesDir.absolutePath, "images")

    override fun getDatabasePath(name: String): Path =
        Path(context.getDatabasePath(name).absolutePath)

    override fun getPreferencePath(name: String): Path =
        Path(context.preferencesDataStoreFile(name).absolutePath)

    override fun getCachePath(name: String, ensureExists: Boolean): Path {
        val path = Path(context.cacheDir.absolutePath, name)
        if (ensureExists) {
            SystemFileSystem.createDirectories(Path(context.cacheDir.absolutePath))
            if (File(path.toString()).isDirectory)
                SystemFileSystem.createDirectories(path)
        }
        return path
    }

    override fun enumerateDatabaseCopies(): List<SavedBackupModel> {
        val savedFilesDir = File(context.filesDir.path + "/Copies")
        return if (savedFilesDir.exists()) {
            savedFilesDir.list()?.map { name ->
                val file = File(savedFilesDir, name)
                SavedBackupModel(
                    name,
                    file.path,
                    file.length()
                )
            } ?: emptyList()
        } else {
            emptyList()
        }
    }

    override fun getFileSize(path: String): Long =
        File(path).length()

    override fun listFiles(path: String): List<String> {
        val dir = File(path)
        if (!dir.exists())
            return emptyList()

        val files = dir.listFiles() ?: return emptyList()
        return files.map { it.name }
    }
}
