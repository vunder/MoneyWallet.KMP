package ru.alexeystarchikov.moneywallet.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import java.io.File

class JVMFileManager : FileManager {
    private class EmptyAutoCloseable : AutoCloseable {
        override fun close() {
        }
    }

    override fun startUsage(path: Path): AutoCloseable = EmptyAutoCloseable()

    override fun getExportsFolder(): Path {
        val userDir = System.getProperty("user.dir")
        return Path(userDir, "exports")
    }

    override fun getBackupsFolder(): Path {
        val userDir = System.getProperty("user.dir")
        return Path(userDir, "backups")
    }

    override fun getImagesFolder(): Path {
        val userDir = System.getProperty("user.dir")
        return Path(userDir, "images")
    }

    override fun getDatabasePath(name: String): Path {
        val userDir = System.getProperty("user.dir")
        return Path(userDir, "databases", name)
    }

    override fun getPreferencePath(name: String): Path {
        val userDir = System.getProperty("user.dir")
        return Path(userDir, "datastore", "$name.preferences_pb")
    }

    override fun getCachePath(name: String): Path {
//        val dir = File(System.getProperty("deployment.user.cachedir"))
        val userDir = System.getProperty("user.dir")
        return Path(userDir, "cache")
    }

    override fun enumerateDatabaseCopies(): List<SavedBackupModel> {
        val userDir = System.getProperty("user.dir")
        val savedFilesDir = File(userDir, "Copies")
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