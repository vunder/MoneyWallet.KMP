package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import kotlin.uuid.Uuid

@Immutable
data class ProjectUiModel(
    val id: Uuid,
    val name: String
)