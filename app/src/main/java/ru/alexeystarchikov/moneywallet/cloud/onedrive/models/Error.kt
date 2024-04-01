package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class Error(
    val code: String,
    val message: String? = null,
    @SerialName("innererror")
    val innerError: Error? = null
)
