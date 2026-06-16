package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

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
    var syncId: String
)
