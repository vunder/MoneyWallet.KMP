package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter

object ScheduleEditHistoryTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: ScheduleEditHistory): Int {
        return value.ordinal
    }

    @JvmStatic
    @TypeConverter
    fun toEnum(value: Int): ScheduleEditHistory {
        return ScheduleEditHistory.entries[value]
    }
}
