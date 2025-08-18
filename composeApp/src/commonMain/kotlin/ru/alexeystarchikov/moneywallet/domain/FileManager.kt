package ru.alexeystarchikov.moneywallet.domain

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel

interface FileManager {
    fun startUsage(path: Path): AutoCloseable
    fun getExportsFolder(): Path
    fun getBackupsFolder(): Path
    fun getImagesFolder(): Path
    fun getDatabasePath(name: String): Path
    fun getPreferencePath(name: String): Path
    fun getCachePath(name: String): Path
    fun enumerateDatabaseCopies(): List<SavedBackupModel>
    fun getFileSize(path: String): Long

    /**
     * Returns list of filenames within the selected @param path
     */
    fun listFiles(path: String): List<String>
}