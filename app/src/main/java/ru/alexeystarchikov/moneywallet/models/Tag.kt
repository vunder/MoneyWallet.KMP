package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

@Entity(
    tableName = "Tags",
    indices = [
        Index(name = "TagsIdIndex", value = ["Id"])
    ]
)
data class Tag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = ""
) : SyncModel() {
    @Ignore
    constructor(name: String) : this(emptyGuid(), name)
}
