package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Entity(tableName = "Tags")
data class Tag(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "Id")
        var id: Int = 0,

        @ColumnInfo(name = "Name")
        var name: String = ""
) : SyncModel() {
    @Ignore
    constructor(name: String) : this(0, name)
}