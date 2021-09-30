package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity
data class ReceiverWithLocation(
    @PrimaryKey
    @ColumnInfo(name = "ReceiverID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "Latitude")
    var latitude: Double = 0.0,

    @ColumnInfo(name = "Longitude")
    var longitude: Double = 0.0
)
