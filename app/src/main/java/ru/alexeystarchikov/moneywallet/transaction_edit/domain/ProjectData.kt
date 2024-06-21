package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Immutable

@Immutable
sealed interface ProjectData {
    data class Project(val fullName: String) : ProjectData
    data class Splits(val splits: Boolean = true) : ProjectData
}
