package ru.alexeystarchikov.moneywallet.transaction_edit.domain

sealed interface ProjectData {
    data class Project(val fullName: String) : ProjectData
    data class Splits(val splits: Boolean = true) : ProjectData
}
