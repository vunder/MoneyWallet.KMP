package ru.alexeystarchikov.moneywallet.models

import androidx.room3.TypeConverter

object LocationSourceEnumTypeConverter {
    @TypeConverter
    fun toInt(value: LocationSourceEnum): Int {
        return value.ordinal
    }

    @TypeConverter
    fun toEnum(value: Int): LocationSourceEnum {
        return LocationSourceEnum.entries[value]
    }
}
