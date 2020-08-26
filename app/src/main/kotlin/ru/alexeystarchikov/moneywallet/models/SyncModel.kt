package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import java.util.*

open class SyncModel(
        @ColumnInfo(name = "SyncId", defaultValue = "00000000-0000-0000-0000-000000000000")
        var syncId: UUID = UUID.randomUUID(),

        @ColumnInfo(name = "UserId")
        var userId: String? = null
) {
    companion object {
        val EMPTY: UUID = UUID.fromString("00000000-0000-0000-0000-000000000000")
    }
}