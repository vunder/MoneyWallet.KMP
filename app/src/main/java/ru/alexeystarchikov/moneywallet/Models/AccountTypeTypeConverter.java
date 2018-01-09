package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

public class AccountTypeTypeConverter {

    @TypeConverter
    public static int toInt(AccountType value) {
        if (value == AccountType.Other)
            return 0xFF;
        return value.ordinal();
    }

    @TypeConverter
    public static AccountType toAccountType(int value) {
        if (value == 0xFF || value == 7)
            return AccountType.Other;
        return AccountType.values()[value];
    }

}
