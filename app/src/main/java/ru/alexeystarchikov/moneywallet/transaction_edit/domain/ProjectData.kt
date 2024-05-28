package ru.alexeystarchikov.moneywallet.transaction_edit.domain

sealed interface ProjectData {
    data class Project(val value: ru.alexeystarchikov.moneywallet.models.Project) :
        ProjectData

    data class Splits(val splits: Boolean = true) : ProjectData
}
