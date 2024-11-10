package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid

@Immutable
data class ProjectUiModel(
    val id: Uuid,
    val name: String
)