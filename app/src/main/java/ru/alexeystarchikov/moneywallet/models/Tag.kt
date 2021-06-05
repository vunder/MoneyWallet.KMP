package ru.alexeystarchikov.moneywallet.models

import androidx.room.*

@Entity(
    tableName = "Tags",
    indices = [
        Index(name = "TagsIdIndex", value = ["Id"])
    ]
)
data class Tag(
    @ColumnInfo(name = "Id")
    var id: Int = 0,

    @ColumnInfo(name = "Name")
    var name: String = ""
) : SyncModel() {
    @Ignore
    constructor(name: String) : this(0, name)
}
