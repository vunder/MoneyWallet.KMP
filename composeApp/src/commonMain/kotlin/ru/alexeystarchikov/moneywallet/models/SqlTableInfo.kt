package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity("sqlite_master")
data class SqlTableInfo(
    @PrimaryKey
    @ColumnInfo("rootpage")
    val rootPage: Int,

    @ColumnInfo("type")
    val type: String,

    @ColumnInfo("name")
    val name: String,

    @ColumnInfo("tbl_name")
    val tableName: String,

    @ColumnInfo("sql")
    val sql: String
)
