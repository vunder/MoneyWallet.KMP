package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

/**
 * Created by alexe on 24.09.2017.
 */

public class BudgetTypeTypeConverter {

    @TypeConverter
    public static int toInt(BudgetType value) {
        return value.ordinal();
    }

    @TypeConverter
    public static BudgetType toEnum(int value) {
        return BudgetType.values()[value];
    }

}
