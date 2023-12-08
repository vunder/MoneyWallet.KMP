package ru.alexeystarchikov.moneywallet.preferences.domain

data class SavedBackupModel(
    val filename: String,
    val length: Long
)
