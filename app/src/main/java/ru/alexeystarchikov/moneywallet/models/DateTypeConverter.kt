package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import java.util.Locale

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

    @JvmStatic
    @TypeConverter
    fun toDate(value: String?): LocalDateTime {
        return try {
            if (value.isNullOrBlank()) currentLocalDateTime() else LocalDateTime.parse(value, FMT)//.replace("T", ""))
        } catch (e: Throwable) {
            val hexValue = (value ?: "")
                .toByteArray()
                .joinToString("") {
                    val x = it.toString(16)
                    if (x.length < 2)
                        "0$x"
                    else
                        x
                }
                .uppercase(Locale.getDefault())
            val properties = mutableMapOf<String, String>(
                "Source" to "DateTypeConverter.toDate",
                "value" to (value ?: ""),
                "value.length" to "${value?.length}",
                "value(hex)" to hexValue,
                "Locale" to Locale.getDefault().toString(),
                "displayName" to Locale.getDefault().displayName
            )
            CrashesHelper.logError(e, properties)
            currentLocalDateTime()
        }
    }

    @JvmStatic
    @TypeConverter
    fun toString(value: LocalDateTime?): String {
        return value?.format(FMT) ?: ""
    }
}
