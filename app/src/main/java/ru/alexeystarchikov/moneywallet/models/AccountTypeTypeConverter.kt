package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter

object AccountTypeTypeConverter {
    @JvmStatic
    @TypeConverter
    fun toInt(value: AccountType): Int {
        return value.int
    }

    @JvmStatic
    @TypeConverter
    fun toAccountType(value: Int): AccountType {
        return AccountType.fromInt(value)
    }
}