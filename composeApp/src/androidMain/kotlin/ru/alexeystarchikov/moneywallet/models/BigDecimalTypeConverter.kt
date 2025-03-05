package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import java.math.BigDecimal

object BigDecimalTypeConverter {
    //    @TypeConverter
    //    public static double toReal(BigDecimal value) {
    //        return value.doubleValue();
    //    }
    //    @TypeConverter
    //    public static BigDecimal toBigDecimal(double value) {
    //        return BigDecimal.valueOf(value);
    //    }
    @JvmStatic
    @TypeConverter
    fun toNullableReal(value: BigDecimal?): Double? {
        return value?.toDouble()
    }

    @JvmStatic
    @TypeConverter
    fun toNullableBigDecimal(value: Double?): BigDecimal? {
        return if (value == null) null else BigDecimal.valueOf(value)
    }
}