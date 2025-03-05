package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter

object BudgetTypeTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: BudgetType): Int {
        return value.ordinal
    }

    @JvmStatic
    @TypeConverter
    fun toEnum(value: Int): BudgetType {
        return BudgetType.entries[value]
    }
}
