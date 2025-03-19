package ru.alexeystarchikov.moneywallet.preferences.database.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager
import java.io.File

class FileManagerImpl(private val context: Context) : FileManager {
    override fun getExportsFolder(): File = File(context.filesDir.path + "/exports")
}