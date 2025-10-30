package ru.alexeystarchikov.moneywallet.preferences.database.domain

data class SavedBackupModel(
    val filename: String,
    val fullpath: String,
    val length: Long
)
