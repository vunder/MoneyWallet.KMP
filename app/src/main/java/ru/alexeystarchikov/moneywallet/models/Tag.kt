package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "Tags",
    indices = [
        Index(name = "TagsIdIndex", value = ["Id"])
    ]
)
data class Tag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = ""
) : SyncModel() {
    @Ignore
    constructor(name: String) : this(emptyGuid(), name)
}
