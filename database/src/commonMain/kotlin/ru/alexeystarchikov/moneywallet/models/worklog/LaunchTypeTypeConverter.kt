package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room3.ColumnTypeConverter

object LaunchTypeTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: LaunchType): Int = value.ordinal

    @ColumnTypeConverter
    fun toAccountType(value: Int): LaunchType = LaunchType.entries[value]
}
