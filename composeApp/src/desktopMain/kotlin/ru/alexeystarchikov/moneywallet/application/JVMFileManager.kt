package ru.alexeystarchikov.moneywallet.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import java.io.File

class JVMFileManager : FileManager {
    private val baseDir =
        if (BuildKonfig.IS_DEBUG_GRADLE_TASK)
        // Using current directory in debug mode
            Path(System.getProperty("user.dir"))
        else
            Path(System.getProperty("user.home"), ".moneywallet")

    override fun getExportsFolder(): Path {
        return Path(baseDir, "exports")
    }

    override fun getBackupsFolder(): Path {
        return Path(baseDir, "backups")
    }

    override fun getImagesFolder(): Path {
        return Path(baseDir, "images")
    }

    override fun getDatabasePath(name: String): Path {
        return Path(baseDir, "databases", name)
    }

    override fun getPreferencePath(name: String): Path {
        return Path(baseDir, "datastore", "$name.preferences_pb")
    }

    override fun getCachePath(name: String): Path {
//        val dir = File(System.getProperty("deployment.user.cachedir"))
        return Path(baseDir, "cache")
    }

    override fun enumerateDatabaseCopies(): List<SavedBackupModel> {
        val savedFilesDir = File(baseDir.toString(), "Copies")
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
