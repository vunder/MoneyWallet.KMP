package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Entity(
    tableName = "Option",
    indices = [
        Index(name = "OptionIdIndex", value = ["OptionID"])
    ]
)
data class Option(
    @PrimaryKey
    @ColumnInfo(name = "OptionID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "Value")
    var value: String? = null
) : SyncModel() {
    @Ignore
    constructor(name: String, value: String?) : this(emptyGuid(), name, value)
}
