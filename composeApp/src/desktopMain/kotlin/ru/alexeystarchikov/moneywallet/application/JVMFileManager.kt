package ru.alexeystarchikov.moneywallet.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import java.io.File

class JVMFileManager : FileManager {
    override fun getExportsFolder(): Path {
        val userDir = File(System.getProperty("user.dir"))
        return Path(userDir.canonicalPath, "exports")
    }

    override fun getBackupsFolder(): Path {
        val userDir = File(System.getProperty("user.dir"))
        return Path(userDir.canonicalPath, "backups")
    }

    override fun getImagesFolder(): Path {
        val userDir = File(System.getProperty("user.dir"))
        return Path(userDir.canonicalPath, "images")
    }

    override fun getDatabasePath(name: String): Path {
        val databasesDir = File(System.getProperty("user.dir"), "databases")
//        val databasesDir = File(System.getProperty("java.io.tmpdir"), "databases")
        return Path(databasesDir.canonicalPath, "databases", name)
    }

    override fun getCachePath(name: String): Path {
//        val dir = File(System.getProperty("deployment.user.cachedir"))
        val dir = File(System.getProperty("user.dir"))
        return Path(dir.canonicalPath, "cache")
    }

    override fun enumerateDatabaseCopies(): List<SavedBackupModel> {
        val userDir = File(System.getProperty("user.dir"))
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