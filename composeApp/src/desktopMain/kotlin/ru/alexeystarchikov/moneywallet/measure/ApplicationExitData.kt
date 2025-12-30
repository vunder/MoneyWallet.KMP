package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApplicationExitData(
    val reason: String,
    val importance: String,
    @SerialName("process_name")
    val processName: String,
    val pid: String,
    val timestamp: String
)
