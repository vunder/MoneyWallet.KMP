package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity

@Entity
data class SqlSequence(
    @ColumnInfo("name")
    val name: String,

    @ColumnInfo("seq")
    val seq: Int
)
