package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

public class AccountTypeTypeConverter {

    @TypeConverter
    public static int toInt(AccountType value) {
        return value.getInt();
    }

    @TypeConverter
    public static AccountType toAccountType(int value) {
        return AccountType.fromInt(value);
    }

}
