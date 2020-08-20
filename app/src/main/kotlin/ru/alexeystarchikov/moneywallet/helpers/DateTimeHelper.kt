package ru.alexeystarchikov.moneywallet.helpers

import java.util.*

object DateTimeHelper {
    @JvmStatic
    val year: Int
        get() = getYear(Calendar.getInstance(Locale.getDefault()).time)

    @JvmStatic
    fun getYear(date: Date): Int {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = date
        return calendar[Calendar.YEAR]
    }

    @JvmStatic
    fun resetTime(calendar: Calendar) {
        calendar[Calendar.AM_PM] = Calendar.AM
        calendar[Calendar.HOUR_OF_DAY] = calendar.getActualMinimum(Calendar.HOUR_OF_DAY)
        calendar[Calendar.MINUTE] = calendar.getActualMinimum(Calendar.MINUTE)
        calendar[Calendar.SECOND] = calendar.getActualMinimum(Calendar.SECOND)
        calendar[Calendar.MILLISECOND] = calendar.getActualMinimum(Calendar.MILLISECOND)
    }
}