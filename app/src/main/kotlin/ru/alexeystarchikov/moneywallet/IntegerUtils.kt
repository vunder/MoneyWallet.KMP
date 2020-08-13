package ru.alexeystarchikov.moneywallet

object IntegerUtils {
    @JvmStatic
    fun valueChanged(value1: Int?, value2: Int?): Boolean {
        val empty1 = value1 == null
        val empty2 = value2 == null
        return empty1 && !empty2 ||
                !empty1 && empty2 ||
                !empty1 &&  /*!empty2 &&*/value1!!.compareTo(value2!!) != 0
    }
}