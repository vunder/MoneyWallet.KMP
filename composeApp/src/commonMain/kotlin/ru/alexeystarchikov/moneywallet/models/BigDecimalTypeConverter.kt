package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import ru.alexeystarchikov.moneywallet.helpers.toDouble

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
        return value?.toDouble()
    }

    @TypeConverter
    fun toNullableBigDecimal(value: Double?): BigDecimal? {
        return if (value == null) null else BigDecimal.fromDouble(value, DECIMAL_MODE)
    }

    private val DECIMAL_MODE = DecimalMode(30, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, 10)
}