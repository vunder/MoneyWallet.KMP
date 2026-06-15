package ru.alexeystarchikov.moneywallet.models

import androidx.room3.TypeConverter

object AccountTypeTypeConverter {
    @TypeConverter
    fun toInt(value: AccountType): Int {
        return value.int
    }

    @TypeConverter
    fun toAccountType(value: Int): AccountType {
        return AccountType.fromInt(value)
    }
}