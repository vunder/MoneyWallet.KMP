package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Ignore
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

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
