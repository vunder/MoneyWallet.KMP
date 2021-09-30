package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo

open class SyncModel(
    @ColumnInfo(name = "UserId")
    var userId: String? = null
)
