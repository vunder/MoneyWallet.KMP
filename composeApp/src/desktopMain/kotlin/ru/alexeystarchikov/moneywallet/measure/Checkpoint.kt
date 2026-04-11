package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.Serializable

@Serializable
internal data class Checkpoint(
    val name: String,
    val timestamp: String
)
