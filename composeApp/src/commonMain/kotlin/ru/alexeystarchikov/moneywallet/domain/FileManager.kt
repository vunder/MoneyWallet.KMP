package ru.alexeystarchikov.moneywallet.domain

import kotlinx.io.files.Path

interface FileManager {
    fun getExportsFolder(): Path
    fun getBackupsFolder(): Path
    fun getImagesFolder(): Path
    fun getDatabasePath(name: String): Path
    fun getPreferencePath(name: String): Path
    fun getCachePath(name: String, ensureExists: Boolean = false): Path
    fun getFileSize(path: String): Long

    /**
     * Returns list of filenames within the selected @param path
     */
    fun listFiles(path: String): List<String>
}
