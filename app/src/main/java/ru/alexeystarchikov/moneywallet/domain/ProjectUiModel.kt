package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import java.util.UUID

@Immutable
data class ProjectUiModel(
    val id: UUID,
    val name: String
)