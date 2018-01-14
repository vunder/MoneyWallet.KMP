package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

/**
 * Created by alexe on 25.09.2017.
 */

public class ScheduleTypeTypeConverter {

    @TypeConverter
    public static int toInt(ScheduleType value) {
        return value.getInt();
    }

    @TypeConverter
    public static ScheduleType toEnum(int value) {
        return ScheduleType.fromInt(value);
    }

}
