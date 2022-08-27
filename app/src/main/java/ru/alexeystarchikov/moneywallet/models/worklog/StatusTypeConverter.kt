package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room.TypeConverter

object StatusTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: Status): Int = value.ordinal

    @JvmStatic
    @TypeConverter
    fun toAccountType(value: Int): Status = Status.values()[value]
}
