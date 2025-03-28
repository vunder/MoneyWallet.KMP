package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager
import java.io.File

class FileManagerImpl : FileManager {
    override fun getExportsFolder(): Path {
//        return Path(System.getProperty("user.dir"))
        return Path(File(".").canonicalPath, "exports")
    }

    override fun getDatabasePath(name: String): Path {
        return Path(File(".").canonicalPath, "databases", name)
    }
}