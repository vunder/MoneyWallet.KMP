package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter

object BudgetTypeTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: BudgetType): Int {
        return value.ordinal
    }

    @ColumnTypeConverter
    fun toEnum(value: Int): BudgetType {
        return BudgetType.entries[value]
    }
}
