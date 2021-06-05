package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter

object VersionChangeTypeEnumTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: VersionChangeTypeEnum): Int {
        return value.ordinal
    }

    @JvmStatic
    @TypeConverter
    fun toEnum(value: Int): VersionChangeTypeEnum {
        return VersionChangeTypeEnum.values()[value]
    }
}