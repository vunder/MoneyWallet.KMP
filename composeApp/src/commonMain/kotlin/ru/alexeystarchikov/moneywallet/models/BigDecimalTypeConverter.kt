package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import com.ionspin.kotlin.bignum.decimal.BigDecimal

object BigDecimalTypeConverter {
    //    @TypeConverter
    //    public static double toReal(BigDecimal value) {
    //        return value.doubleValue();
    //    }
    //    @TypeConverter
    //    public static BigDecimal toBigDecimal(double value) {
    //        return BigDecimal.valueOf(value);
    //    }
    @TypeConverter
    fun toNullableReal(value: BigDecimal?): Double? {
        return value?.doubleValue()
    }

    @TypeConverter
    fun toNullableBigDecimal(value: Double?): BigDecimal? {
        return if (value == null) null else BigDecimal.fromDouble(value)
    }
}