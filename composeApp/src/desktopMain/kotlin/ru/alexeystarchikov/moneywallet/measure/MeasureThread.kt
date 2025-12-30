package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.Serializable

@Serializable
data class MeasureThread(
    val name: String,
    val frames: List<Frame>,
)
