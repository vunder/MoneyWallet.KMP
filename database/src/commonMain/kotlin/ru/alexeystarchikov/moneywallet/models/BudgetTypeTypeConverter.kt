package ru.alexeystarchikov.moneywallet.models

import androidx.room3.TypeConverter

object BudgetTypeTypeConverter {
    @TypeConverter
    fun toInt(value: BudgetType): Int {
        return value.ordinal
    }

    @TypeConverter
    fun toEnum(value: Int): BudgetType {
        return BudgetType.entries[value]
    }
}
