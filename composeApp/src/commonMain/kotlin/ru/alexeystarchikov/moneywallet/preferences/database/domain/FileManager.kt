package ru.alexeystarchikov.moneywallet.preferences.database.domain

import java.io.File

interface FileManager {
    fun getExportsFolder(): File
}