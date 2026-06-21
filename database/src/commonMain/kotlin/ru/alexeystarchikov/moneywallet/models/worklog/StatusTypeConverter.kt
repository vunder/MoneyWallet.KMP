package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room3.ColumnTypeConverter

object StatusTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: Status): Int = value.ordinal

    @ColumnTypeConverter
    fun toAccountType(value: Int): Status = Status.entries[value]
}
