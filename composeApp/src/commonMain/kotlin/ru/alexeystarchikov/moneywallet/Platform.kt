package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Composable

interface Platform {
    val name: String
    val deviceName: String
    val platform: String
    val isDebug: Boolean

    val language: String
    val country: String
    fun getShortWeekNames(): List<String>
    fun getWeekNames(): List<String>
    fun getShortMonthNames(): List<String>
    fun getMonthNames(): List<String>
    val decimalSeparator: String
    val groupingSeparator: String

    //    val dateFormat: String
//    val dateTimeFormat: String
    val shortDateFormat: String
    val shortTimeFormat: String

    /**
     * Week day in ISO (1..7)
     */
    val firstDayOfWeek: Int
    fun getFirstDayOfWeek(locale: String): Int

    val timeZoneSeconds: Int

    fun formatNumber(value: Float, digits: Int? = null): String
    fun formatNumber(value: Double, digits: Int? = null): String
    fun formatNumber(value: Double, decimalSeparator: Char, groupingSeparator: Char): String
    fun getNumberFormatter(decimalSeparator: Char, groupingSeparator: Char): NumberFormatter

    @Composable
    fun isPortrait(): Boolean
}

expect fun getPlatform(): Platform

private var platform: Platform? = null

val currentPlatform: Platform
    get() {
        if (platform == null)
            platform = getPlatform()
        return platform!!
    }