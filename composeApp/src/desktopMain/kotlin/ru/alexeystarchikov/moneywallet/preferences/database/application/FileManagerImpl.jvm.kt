package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager
import java.io.File

class FileManagerImpl : FileManager {
    override fun getExportsFolder(): Path {
        val userDir = File(System.getProperty("user.dir"))
        return Path(userDir.canonicalPath, "exports")
    }

    override fun getBackupsFolder(): Path {
        val userDir = File(System.getProperty("user.dir"))
        return Path(userDir.canonicalPath, "backups")
    }

    override fun getDatabasePath(name: String): Path {
        val databasesDir = File(System.getProperty("user.dir"), "databases")
        return Path(databasesDir.canonicalPath, "databases", name)
    }
}