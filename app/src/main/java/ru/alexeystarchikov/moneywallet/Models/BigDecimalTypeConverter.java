package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.TypeConverter;
import android.support.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Created by alexe on 25.09.2017.
 */

public class BigDecimalTypeConverter {

//    @TypeConverter
//    public static double toReal(BigDecimal value) {
//        return value.doubleValue();
//    }

//    @TypeConverter
//    public static BigDecimal toBigDecimal(double value) {
//        return BigDecimal.valueOf(value);
//    }

    @TypeConverter
    public static Double toNullableReal(@Nullable BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }

    @TypeConverter
    public static BigDecimal toNullableBigDecimal(@Nullable Double value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

}
