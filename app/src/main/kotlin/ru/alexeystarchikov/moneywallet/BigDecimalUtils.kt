package ru.alexeystarchikov.moneywallet

import java.math.BigDecimal

object BigDecimalUtils {
    @JvmStatic
    fun valueChanged(value1: BigDecimal?, value2: BigDecimal?): Boolean {
        val empty1 = value1 == null
        val empty2 = value2 == null
        return empty1 && !empty2 ||
                !empty1 && empty2 ||
                !empty1 &&  /*!empty2 &&*/value1!!.compareTo(value2) != 0
    }
}