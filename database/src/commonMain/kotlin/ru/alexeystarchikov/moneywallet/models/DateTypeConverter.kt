package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnTypeConverter
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.char

object DateTypeConverter {
    // yyyy-MM-dd HH:mm:ss
    private val FMT by lazy {
        LocalDateTime.Format {
            year()
            char('-')
            monthNumber()
            char('-')
            day()
            char(' ')
            hour()
            char(':')
            minute()
            char(':')
            second()
        }
    }

    @ColumnTypeConverter
    fun toDate(value: String?): LocalDateTime? {
        return try {
            if (value.isNullOrBlank()) null else LocalDateTime.parse(value, FMT)//.replace("T", ""))
        } catch (e: Throwable) {
            val hexValue = (value ?: "")
                .encodeToByteArray()
                .joinToString("") {
                    val x = it.toString(16)
                    if (x.length < 2)
                        "0$x"
                    else
                        x
                }
                .uppercase()
            val properties = mutableMapOf(
                "Source" to "DateTypeConverter.toDate",
                "value" to (value ?: ""),
                "value.length" to "${value?.length}",
                "value(hex)" to hexValue
            )
//            CrashesHelper.logError(e, properties)
            null
        }
    }

    fun toString(value: LocalDateTime): String {
        return value.format(FMT)
    }

    @ColumnTypeConverter
    fun toNullableString(value: LocalDateTime?): String? {
        return value?.format(FMT)
    }
}
