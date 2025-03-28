package ru.alexeystarchikov.moneywallet.preferences.database.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager

class FileManagerImpl : FileManager {
    override fun getExportsFolder(): Path {
        TODO("Not yet implemented")
    }

    override fun getDatabasePath(name: String): Path {
        TODO("Not yet implemented")
    }
}