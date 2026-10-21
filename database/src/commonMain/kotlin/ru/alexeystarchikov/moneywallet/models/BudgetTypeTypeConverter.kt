package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter

object BudgetTypeTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: BudgetType): Int {
        return value.ordinal
    }

    @ColumnTypeConverter
    fun toEnum(value: Int): BudgetType {
        // Unknown values (e.g. synced from a newer app version) must not crash reading budgets
        return BudgetType.entries.getOrElse(value) { BudgetType.Monthly }
    }
}
