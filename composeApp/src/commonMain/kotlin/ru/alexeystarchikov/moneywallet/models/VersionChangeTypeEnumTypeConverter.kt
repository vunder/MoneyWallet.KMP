package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter

object VersionChangeTypeEnumTypeConverter {
    @TypeConverter
    fun toInt(value: VersionChangeTypeEnum): Int {
        return value.ordinal
    }

    @TypeConverter
    fun toEnum(value: Int): VersionChangeTypeEnum {
        return VersionChangeTypeEnum.entries[value]
    }
}
