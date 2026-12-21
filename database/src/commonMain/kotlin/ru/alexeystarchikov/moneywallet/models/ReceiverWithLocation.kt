package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity
data class ReceiverWithLocation(
    @PrimaryKey
    @ColumnInfo(name = "ReceiverID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String? = null,

    @ColumnInfo(name = "FullName")
    var fullName: String? = null,

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "Latitude")
    var latitude: Double = 0.0,

    @ColumnInfo(name = "Longitude")
    var longitude: Double = 0.0
)
