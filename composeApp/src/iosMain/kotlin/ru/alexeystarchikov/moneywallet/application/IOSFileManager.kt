package ru.alexeystarchikov.moneywallet.application

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSURL
import ru.alexeystarchikov.moneywallet.applicationDirectory
import ru.alexeystarchikov.moneywallet.cacheDirectory
import ru.alexeystarchikov.moneywallet.documentDirectory
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel

@OptIn(ExperimentalForeignApi::class)
class IOSFileManager : FileManager {
    private class PathUsageWrapper(path: Path) : AutoCloseable {
        private val pathUrl = NSURL.fileURLWithPath(path.toString(), isDirectory = true)

        override fun close() {
            pathUrl.stopAccessingSecurityScopedResource()
        }

        init {
            pathUrl.startAccessingSecurityScopedResource()
        }
    }

    override fun startUsage(path: Path): AutoCloseable = PathUsageWrapper(path)

    override fun getExportsFolder(): Path {
        return Path(documentDirectory(), "exports")
    }

    override fun getBackupsFolder(): Path {
        return Path(applicationDirectory(), "backups")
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

    override fun getCachePath(name: String): Path {
        return Path(cacheDirectory(), name)
    }

    override fun enumerateDatabaseCopies(): List<SavedBackupModel> {
        val path = Path(applicationDirectory(), "Copies")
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