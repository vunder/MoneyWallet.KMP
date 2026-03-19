package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity
data class SqlSequence(
    @ColumnInfo("name")
    val name: String,

    @ColumnInfo("seq")
    val seq: Int
)
