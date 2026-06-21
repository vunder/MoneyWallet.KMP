package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter

object ScheduleEditHistoryTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: ScheduleEditHistory): Int {
        return value.ordinal
    }

    @ColumnTypeConverter
    fun toEnum(value: Int): ScheduleEditHistory {
        return ScheduleEditHistory.entries[value]
    }
}
