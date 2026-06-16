package ru.alexeystarchikov.moneywallet.models

import androidx.room3.TypeConverter

object BudgetEditHistoryConverter {
    @TypeConverter
    fun toInt(value: BudgetEditHistory): String {
        return value.name
    }

    @TypeConverter
    fun toEnum(value: String): BudgetEditHistory {
        return BudgetEditHistory.valueOf(value)
    }
}
