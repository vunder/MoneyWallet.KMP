package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern

@OptIn(FormatStringsInDatetimeFormats::class)
fun String.getSafeDateFormat(): DateTimeFormat<LocalDate> {
    val df = this
//    val df1 = df.replace(" a", "").trim()
    try {
        return LocalDate.Format { byUnicodePattern(df) }
    } catch (ex: Throwable) {
//        KoinPlatform.getKoin().get<CrashLogger>().logError(
//            ex,
//            "Apply date format",
//            mutableMapOf("DateFormat" to df, "DateFormat1" to df1)
//        )
        return LocalDate.Format { byUnicodePattern("dd.MM.y") }
    }
}

@OptIn(FormatStringsInDatetimeFormats::class)
fun String.getSafeTimeFormat(): DateTimeFormat<LocalTime> {
    val tf = this
    val tf1 = tf
        .replace('h', 'H')
        .replace(" a", "").trim()
    try {
        return LocalTime.Format { byUnicodePattern(tf1) }
    } catch (_: Throwable) {
//            CrashesHelper.logError(
//                ex,
//                "Apply time format",
//                mutableMapOf("TimeFormat" to tf, "TimeFormat1" to tf1)
//            )
        return LocalTime.Format { byUnicodePattern("HH:mm") }
    }
}
