package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Immutable
data class ProjectUiModel(
    val id: Uuid,
    val name: String
)