package ru.alexeystarchikov.moneywallet.helpers

fun String?.removeLineBreaks(): String? {
    return this?.replace("\r", "\r\n")?.replace("\r\n\n", "\r\n")
}
