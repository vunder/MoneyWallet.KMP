package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter

object LocationSourceEnumTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: LocationSourceEnum): Int {
        return value.ordinal
    }

    @JvmStatic
    @TypeConverter
    fun toEnum(value: Int): LocationSourceEnum {
        return LocationSourceEnum.entries[value]
    }
}
