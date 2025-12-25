package ru.alexeystarchikov.moneywallet.domain

data class AppVersionUpdateSuggestion(
    val currentVersion: String,
    val newVersion: String,
    val url: String
)
