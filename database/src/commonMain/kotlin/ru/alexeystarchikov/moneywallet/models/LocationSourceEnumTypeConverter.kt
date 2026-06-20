package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter

object LocationSourceEnumTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: LocationSourceEnum): Int {
        return value.ordinal
    }

    @ColumnTypeConverter
    fun toEnum(value: Int): LocationSourceEnum {
        return LocationSourceEnum.entries[value]
    }
}
