package ru.alexeystarchikov.moneywallet.cloud.yandex.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DiskInfo(
    @SerialName("trash_size")
    val trashSize: Long,

    @SerialName("total_space")
    val totalSpace: Long,

    @SerialName("used_space")
    val usedSpace: Long
)
