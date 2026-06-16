package ru.alexeystarchikov.moneywallet.models

import androidx.room3.TypeConverter
import ru.alexeystarchikov.moneywallet.models.ScheduleType.Companion.fromInt

object ScheduleTypeTypeConverter {
    @TypeConverter
    fun toInt(value: ScheduleType): Int {
        return value.getInt()
    }

    @TypeConverter
    fun toEnum(value: Int): ScheduleType {
        return fromInt(value)
    }
}