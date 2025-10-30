package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room.TypeConverter

object LaunchTypeTypeConverter {
    @TypeConverter
    fun toInt(value: LaunchType): Int = value.ordinal

    @TypeConverter
    fun toAccountType(value: Int): LaunchType = LaunchType.entries[value]
}
