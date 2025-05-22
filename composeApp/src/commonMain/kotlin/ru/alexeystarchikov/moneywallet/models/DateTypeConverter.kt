package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime

object DateTypeConverter {
    // yyyy-MM-dd HH:mm:ss
    private val FMT by lazy {
        LocalDateTime.Format {
            year()
            char('-')
            monthNumber()
            char('-')
            dayOfMonth()
            char(' ')
            hour()
            char(':')
            minute()
            char(':')
            second()
        }
    }

    @TypeConverter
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
            CrashesHelper.logError(e, properties)
            currentLocalDateTime()
        }
    }

    fun toString(value: LocalDateTime): String {
        return value.format(FMT)
    }

    @TypeConverter
    fun toNullableString(value: LocalDateTime?): String? {
        return value?.format(FMT)
    }
}
