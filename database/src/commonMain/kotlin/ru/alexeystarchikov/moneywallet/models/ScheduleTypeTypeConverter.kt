package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter
import ru.alexeystarchikov.moneywallet.models.ScheduleType.Companion.fromInt

object ScheduleTypeTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: ScheduleType): Int {
        return value.getInt()
    }

    @ColumnTypeConverter
    fun toEnum(value: Int): ScheduleType {
        return fromInt(value)
    }
}
