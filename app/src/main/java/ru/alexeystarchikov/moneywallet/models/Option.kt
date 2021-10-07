package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "Option",
    indices = [
        Index(name = "OptionIdIndex", value = ["OptionID"])
    ]
)
data class Option(
    @PrimaryKey
    @ColumnInfo(name = "OptionID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "Value")
    var value: String? = null
) : SyncModel() {
    @Ignore
    constructor(name: String, value: String?) : this(emptyGuid(), name, value)
}
