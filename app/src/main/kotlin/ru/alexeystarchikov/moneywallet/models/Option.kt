package ru.alexeystarchikov.moneywallet.models

import androidx.room.*

@Entity(
    tableName = "Option",
    indices = [
        Index(name = "OptionIdIndex", value = ["OptionID"])
    ]
)
data class Option(
    @ColumnInfo(name = "OptionID")
    var id: Int = 0,

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "Value")
    var value: String? = null
) : SyncModel() {
    @Ignore
    constructor(name: String, value: String?) : this(0, name, value)
}
