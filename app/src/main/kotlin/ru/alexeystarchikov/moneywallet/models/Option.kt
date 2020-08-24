package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Entity(tableName = "Option")
data class Option(
        @PrimaryKey(autoGenerate = true)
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