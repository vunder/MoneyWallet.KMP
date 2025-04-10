package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.dao.documentDirectory
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager

class FileManagerImpl : FileManager {
    override fun getExportsFolder(): Path {
        return Path(documentDirectory(), "exports")
    }

    override fun getBackupsFolder(): Path {
        return Path(documentDirectory(), "backups")
    }

    override fun getDatabasePath(name: String): Path {
        return Path(documentDirectory(), "databases", name)
    }
}