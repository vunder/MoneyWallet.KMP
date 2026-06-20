package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter

object AccountTypeTypeConverter {
    @ColumnTypeConverter
    fun toInt(value: AccountType): Int {
        return value.int
    }

    @ColumnTypeConverter
    fun toAccountType(value: Int): AccountType {
        return AccountType.fromInt(value)
    }
}
