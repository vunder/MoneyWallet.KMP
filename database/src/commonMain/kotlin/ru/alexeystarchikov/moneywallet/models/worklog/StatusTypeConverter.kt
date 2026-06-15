package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room3.TypeConverter

object StatusTypeConverter {
    @TypeConverter
    fun toInt(value: Status): Int = value.ordinal

    @TypeConverter
    fun toAccountType(value: Int): Status = Status.entries[value]
}
