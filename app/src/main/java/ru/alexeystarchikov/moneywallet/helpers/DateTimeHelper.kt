package ru.alexeystarchikov.moneywallet.helpers

import java.util.*

object DateTimeHelper {
    @JvmStatic
    val year: Int
        get() = Calendar.getInstance(Locale.getDefault()).time.getDateYear()
}

fun Calendar.resetTime(): Calendar {
    this[Calendar.AM_PM] = Calendar.AM
    this[Calendar.HOUR_OF_DAY] = this.getActualMinimum(Calendar.HOUR_OF_DAY)
    this[Calendar.MINUTE] = this.getActualMinimum(Calendar.MINUTE)
    this[Calendar.SECOND] = this.getActualMinimum(Calendar.SECOND)
    this[Calendar.MILLISECOND] = this.getActualMinimum(Calendar.MILLISECOND)
    return this
}

fun Date.getDateYear(): Int {
    Calendar.getInstance(Locale.getDefault()).apply {
        time = this@getDateYear
        return this[Calendar.YEAR]
    }
}
