package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

/**
 * Created by alexe on 25.09.2017.
 */

public class LocationSourceEnumTypeConverter {

    @TypeConverter
    public static int toInt(LocationSourceEnum value) {
        return value.ordinal();
    }

    @TypeConverter
    public static LocationSourceEnum toEnum(int value) {
        return LocationSourceEnum.values()[value];
    }

}
