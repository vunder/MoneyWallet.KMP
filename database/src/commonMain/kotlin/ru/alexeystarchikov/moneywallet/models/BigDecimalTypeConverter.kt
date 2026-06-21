package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter
import com.ionspin.kotlin.bignum.decimal.BigDecimal

object BigDecimalTypeConverter {
    //    @ColumnTypeConverter
    //    public static double toReal(BigDecimal value) {
    //        return value.doubleValue();
    //    }
    //    @ColumnTypeConverter
    //    public static BigDecimal toBigDecimal(double value) {
    //        return BigDecimal.valueOf(value);
    //    }
    @ColumnTypeConverter
    fun toNullableReal(value: BigDecimal?): Double? {
        return value?.doubleValue(false)
    }

    @ColumnTypeConverter
    fun toNullableBigDecimal(value: Double?): BigDecimal? {
        return if (value == null) null else BigDecimal.fromDouble(value, DECIMAL_MODE)
    }

    val DECIMAL_MODE = ru.alexeystarchikov.moneywallet.extensions.DECIMAL_MODE
}
