package ru.alexeystarchikov.moneywallet.helpers

actual fun Double.format(fraction: Int): String {
    val df = java.text.DecimalFormat()
    df.isGroupingUsed = true
    df.minimumFractionDigits = fraction
    df.maximumFractionDigits = fraction
    df.isDecimalSeparatorAlwaysShown = false
    return df.format(this)
}

actual fun Float.format(fraction: Int): String {
    val df = java.text.DecimalFormat()
    df.isGroupingUsed = true
    df.minimumFractionDigits = fraction
    df.maximumFractionDigits = fraction
    df.isDecimalSeparatorAlwaysShown = false
    return df.format(this)
}
