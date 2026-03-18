package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class SqlColumnInfo(
    @PrimaryKey
    @ColumnInfo("cid")
    val id: Int,

    @ColumnInfo("name")
    val name: String,

    @ColumnInfo("type")
    val type: String,

    @ColumnInfo("notnull")
    val notNull: Boolean,

    @ColumnInfo("ok")
    val isPK: Boolean
)
