package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;

import java.text.DateFormat;
import java.util.Date;

/**
 * Created by alexe on 24.09.2017.
 */

public class VersionChangeTypeEnumTypeConverter {

    @TypeConverter
    public static int toInt(VersionChangeTypeEnum value) {
        return value.ordinal();
    }

    @TypeConverter
    public static VersionChangeTypeEnum toEnum(int value) {
        return VersionChangeTypeEnum.values()[value];
    }

}
