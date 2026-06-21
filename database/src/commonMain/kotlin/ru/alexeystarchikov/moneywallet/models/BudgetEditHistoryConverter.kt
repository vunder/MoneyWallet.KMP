package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter

object BudgetEditHistoryConverter {
    @ColumnTypeConverter
    fun toInt(value: BudgetEditHistory): String {
        return value.name
    }

    @ColumnTypeConverter
    fun toEnum(value: String): BudgetEditHistory {
        return BudgetEditHistory.valueOf(value)
    }
}
