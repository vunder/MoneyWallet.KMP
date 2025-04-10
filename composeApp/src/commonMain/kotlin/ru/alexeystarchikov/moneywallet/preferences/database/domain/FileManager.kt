package ru.alexeystarchikov.moneywallet.preferences.database.domain

import kotlinx.io.files.Path

interface FileManager {
    fun getExportsFolder(): Path
    fun getBackupsFolder(): Path
    fun getDatabasePath(name: String): Path
}