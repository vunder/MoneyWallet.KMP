package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room.TypeConverter

object LaunchTypeTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: LaunchType): Int = value.ordinal

    @JvmStatic
    @TypeConverter
    fun toAccountType(value: Int): LaunchType = LaunchType.values()[value]
}
