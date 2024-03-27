package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ItemReference(
    @SerialName("driveId")
    var driveId: String,

    /**
     * The Id.
     */
    @SerialName("id")
    var id: String,

    /**
     * The Path.
     */
    @SerialName("path")
    var path: String
)
