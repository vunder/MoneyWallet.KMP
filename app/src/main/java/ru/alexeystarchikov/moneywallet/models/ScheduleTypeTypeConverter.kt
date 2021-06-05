package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import ru.alexeystarchikov.moneywallet.models.ScheduleType.Companion.fromInt

object ScheduleTypeTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: ScheduleType): Int {
        return value.getInt()
    }

    @JvmStatic
    @TypeConverter
    fun toEnum(value: Int): ScheduleType {
        return fromInt(value)
    }
}