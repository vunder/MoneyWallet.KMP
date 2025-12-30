package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MemoryUsageAbsoluteData(
    @SerialName("max_memory")
    val maxMemory: Long,
    @SerialName("used_memory")
    val usedMemory: Long,
    @SerialName("interval")
    val interval: Long
)
