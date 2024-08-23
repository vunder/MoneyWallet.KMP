package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import kotlinx.serialization.Serializable

@Serializable
open class SyncModel(
    @ColumnInfo(name = "UserId")
    var userId: String? = null
)
