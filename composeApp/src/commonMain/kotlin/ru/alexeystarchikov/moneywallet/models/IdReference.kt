package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.uuid.ExperimentalUuidApi

@Entity(
    tableName = "IdReference",
    indices = [
        Index(name = "IdReference_TableNameAndIdIndex", value = ["TableName", "Id"]),
    ]
)
data class IdReference(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "pk")
    var pk: Int,

    @ColumnInfo(name = "TableName")
    var tableName: String,

    @ColumnInfo(name = "Id")
    var id: Int,

    @ColumnInfo(name = "SyncId")
    var syncId: String?
)
