package ru.alexeystarchikov.moneywallet.models

import androidx.room3.TypeConverter

object ScheduleEditHistoryTypeConverter {
    @TypeConverter
    fun toInt(value: ScheduleEditHistory): Int {
        return value.ordinal
    }

    @TypeConverter
    fun toEnum(value: Int): ScheduleEditHistory {
        return ScheduleEditHistory.entries[value]
    }
}
