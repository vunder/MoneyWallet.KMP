package ru.alexeystarchikov.moneywallet.helpers

import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter

actual fun Double.format(fraction: Int): String {
    val formatter = NSNumberFormatter()
    formatter.minimumFractionDigits = 0u
    formatter.maximumFractionDigits = fraction.toULong()
    formatter.maximumIntegerDigits = 3u
    formatter.numberStyle = 1u //Decimal
    return formatter.stringFromNumber(NSNumber(this))!!
}

actual fun Float.format(fraction: Int): String {
    val formatter = NSNumberFormatter()
    formatter.minimumFractionDigits = 0u
    formatter.maximumFractionDigits = fraction.toULong()
    formatter.maximumIntegerDigits = 3u
    formatter.numberStyle = 1u //Decimal
    return formatter.stringFromNumber(NSNumber(this))!!
}