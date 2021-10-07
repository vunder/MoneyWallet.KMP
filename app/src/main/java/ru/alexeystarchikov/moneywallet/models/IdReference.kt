package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import java.util.*

@Entity(
    tableName = "IdReference",
    indices = [
        Index(name = "IdReference_TableNameAndIdIndex", value = ["TableName", "Id"]),
    ]
)
@TypeConverters(UUIDTypeConverter::class)
data class IdReference(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "pk")
    var pk: Int,

    @ColumnInfo(name = "TableName")
    var tableName: String,

    @ColumnInfo(name = "Id")
    var id: Int,

    @ColumnInfo(name = "SyncId")
    var syncId: UUID
)
