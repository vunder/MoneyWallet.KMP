package ru.alexeystarchikov.moneywallet

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.preferredLanguages
import platform.Foundation.secondsFromGMT
import platform.UIKit.UIDevice
import kotlin.collections.plus
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
class IOSPlatform : Platform {
    override val name: String =
        UIDevice.currentDevice.systemName + " " + UIDevice.currentDevice.systemVersion
    override val deviceName: String = UIDevice.currentDevice.model
    override val platform: String = "ios"
    override val isDebug: Boolean
        get() = kotlin.native.Platform.isDebugBinary
    override val store: String
        get() = "apple-store"

    override val language: String
        get() {
            val prefLang = NSLocale.preferredLanguages[0].toString()
            return prefLang.split('-').firstOrNull() ?: prefLang
        }

    override val country: String
        get() {
            val prefLang = NSLocale.preferredLanguages[0].toString()
            return prefLang.split('-').drop(1).firstOrNull() ?: prefLang
        }

    override fun getShortWeekNames(): List<String> {
        val weekDays = NSDateFormatter()
            .apply { setLocale(NSLocale(language)) }
            .shortWeekdaySymbols
            .map { it.toString() }
        // Monday..Saturday + Sunday
        return weekDays.slice(1..<weekDays.size) + weekDays[0]
    }

    override fun getWeekNames(): List<String> {
        val weekDays = NSDateFormatter()
            .apply { setLocale(NSLocale(language)) }
            .weekdaySymbols
            .map { it.toString() }
        // Monday..Saturday + Sunday
        return weekDays.slice(1..<weekDays.size) + weekDays[0]
    }

    override fun getShortMonthNames(): List<String> {
        return NSDateFormatter()
            .apply { setLocale(NSLocale(language)) }
            .shortMonthSymbols
            .map { it.toString() }
    }

    override fun getMonthNames(): List<String> {
        return NSDateFormatter()
            .apply { setLocale(NSLocale(language)) }
            .standaloneMonthSymbols()
            .map { it.toString() }
    }

    override val decimalSeparator: String
        get() = NSNumberFormatter().apply { setLocale(NSLocale(language)) }.decimalSeparator
    override val groupingSeparator: String
        get() = NSNumberFormatter().apply { setLocale(NSLocale(language)) }.groupingSeparator

    //    override val dateFormat: String
//        get() = NSDateFormatter().apply {
//            timeStyle = 0u // none
//        }.dateFormat
//    override val dateTimeFormat: String
//        get() = NSDateFormatter().dateFormat
    override val shortDateFormat: String
        get() {
            val dateFormatter = NSDateFormatter.new()!!
            dateFormatter.setLocale(NSLocale(language))
            dateFormatter.dateStyle = 1u //short
            dateFormatter.timeStyle = 0u //none
            return dateFormatter.dateFormat
        }

    override val shortTimeFormat: String
        get() {
            val dateFormatter = NSDateFormatter.new()!!
            dateFormatter.setLocale(NSLocale(language))
            dateFormatter.dateStyle = 0u //none
            dateFormatter.timeStyle = 1u //short
            return dateFormatter.dateFormat
        }

    override val firstDayOfWeek: Int
        get() {
            return getFirstDayOfWeek(language)
        }

    override fun getFirstDayOfWeek(locale: String): Int {
        val calendar = NSCalendar(NSCalendarIdentifierGregorian)
        calendar.locale = NSLocale(locale)
        return calendar.firstWeekday.toInt() - 1
    }

    override val timeZoneSeconds: Int
        get() = NSTimeZone.new()?.secondsFromGMT?.toInt() ?: 0

    override fun formatNumber(value: Float, digits: Int?): String {
        val numberFormat = NSNumberFormatter().apply {
            setLocale(NSLocale(language))
            setNumberStyle(1u) //Decimal
        }
        if (digits != null) {
            numberFormat.minimumFractionDigits = 0u
            numberFormat.maximumFractionDigits = digits.toULong()
        }
        return numberFormat.stringFromNumber(NSNumber(value)) ?: ""
    }

    override fun formatNumber(value: Double, digits: Int?): String {
        val numberFormat = NSNumberFormatter().apply {
            setLocale(NSLocale(language))
            setNumberStyle(1u) //Decimal
        }
        if (digits != null) {
            numberFormat.minimumFractionDigits = 0u
            numberFormat.maximumFractionDigits = digits.toULong()
        }
        return numberFormat.stringFromNumber(NSNumber(value)) ?: ""
    }

    override fun formatNumber(
        value: Double,
        decimalSeparator: Char,
        groupingSeparator: Char
    ): String {
        return getNumberFormatter(decimalSeparator, groupingSeparator).format(value)
    }

    override fun getNumberFormatter(
        decimalSeparator: Char,
        groupingSeparator: Char
    ): NumberFormatter = object : NumberFormatter {
        val numberFormat = NSNumberFormatter.new()!!.apply {
            setLocale(NSLocale(language))
            setNumberStyle(1u) //Decimal
            this.decimalSeparator = decimalSeparator.toString()
            this.groupingSeparator = groupingSeparator.toString()
        }

        override fun format(value: Double): String {
            return numberFormat.stringFromNumber(NSNumber(value)) ?: ""
        }
    }
}

actual fun getPlatform(): Platform = IOSPlatform()
