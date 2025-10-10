package ru.alexeystarchikov.moneywallet.application

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import ru.alexeystarchikov.moneywallet.cacheDirectory
import ru.alexeystarchikov.moneywallet.documentDirectory
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel

@OptIn(ExperimentalForeignApi::class)
class IOSFileManager : FileManager {
    override fun getExportsFolder(): Path {
        return Path(documentDirectory(), "exports")
    }

    override fun getBackupsFolder(): Path {
        return Path(documentDirectory(), "backups")
    }

    override fun getImagesFolder(): Path {
        return Path(documentDirectory(), "images")
    }

    override fun getDatabasePath(name: String): Path {
        return Path(documentDirectory(), name)
    }

    override fun getPreferencePath(name: String): Path {
        return Path(documentDirectory(), "$name.preferences_pb")
    }

    override fun getCachePath(name: String, ensureExists: Boolean): Path {
        val path = Path(cacheDirectory(), name)
        if (ensureExists) {
            SystemFileSystem.createDirectories(Path(cacheDirectory()))
//            if (File(path.toString()).isDirectory)
//                SystemFileSystem.createDirectories(path)
        }
        return path
    }

    override fun enumerateDatabaseCopies(): List<SavedBackupModel> {
        val path = Path(documentDirectory(), "Copies")
        return listFiles(path.toString())
            .map {
                val fullPath = Path(path, it).toString()
                SavedBackupModel(
                    filename = it,
                    fullpath = fullPath,
                    length = getFileSize(fullPath)
                )
            }
    }

    override fun getFileSize(path: String): Long {
        val attributes = NSFileManager.defaultManager().attributesOfItemAtPath(path, null)
        val sizeFromAttributes = attributes?.get(NSFileSize) as? Long
        return sizeFromAttributes ?: 0
    }

    override fun listFiles(path: String): List<String> {
        val nsContent = NSFileManager.defaultManager().contentsOfDirectoryAtPath(path, null)

        return (nsContent?.filterNotNull() ?: emptyList())
            .mapNotNull { it as? String }
    }
}
