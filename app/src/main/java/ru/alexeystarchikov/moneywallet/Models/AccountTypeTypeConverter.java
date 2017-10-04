package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

import java.text.DateFormat;
import java.util.Date;

/**
 * Created by alexe on 24.09.2017.
 */

public class AccountTypeTypeConverter {

    @TypeConverter
    public static int toInt(AccountType value) {
        return value.ordinal();
    }

    @TypeConverter
    public static AccountType toAccountType(int value) {
        if (value == 0xFF)
            return AccountType.Other;
        return AccountType.values()[value];
    }

}
