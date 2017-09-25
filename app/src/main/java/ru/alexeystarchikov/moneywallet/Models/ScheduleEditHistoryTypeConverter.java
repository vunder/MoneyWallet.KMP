package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

/**
 * Created by alexe on 25.09.2017.
 */

public class ScheduleEditHistoryTypeConverter {

    @TypeConverter
    public static int toInt(ScheduleEditHistory value) {
        return value.ordinal();
    }

    @TypeConverter
    public static ScheduleEditHistory toEnum(int value) {
        return ScheduleEditHistory.values()[value];
    }

}
