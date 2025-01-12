package ru.alexeystarchikov.moneywallet.cloud.yandex.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DiskInfo(
    @SerialName("trash_size")
    val trashSize: Long = 0,

    @SerialName("total_space")
    val totalSpace: Long = 0,

    @SerialName("used_space")
    val usedSpace: Long = 0
)
