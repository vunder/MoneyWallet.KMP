package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import com.microsoft.appcenter.crashes.Crashes
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

object DateTypeConverter {
    private val locale = Locale.getDefault()
    private val simpleDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", locale)

    @JvmStatic
    @TypeConverter
    fun toDate(value: String?): Date {
        return try {
            if (value == null) Date() else simpleDate.parse(value)
        } catch (e: Exception) {
            val hexValue = (value ?: "")
                    .toByteArray()
                    .joinToString("") {
                        val x = it.toString(16)
                        if (x.length < 2)
                            "0$x"
                        else
                            x
                    }
                    .toUpperCase(Locale.getDefault())
            val properties = mutableMapOf<String, String>(
                    "Source" to "DateTypeConverter.toDate",
                    "value" to "\"$value\"",
                    "value.length" to "${value?.length}",
                    "value(hex)" to hexValue,
                    "simpleDate.toLocalizedPattern" to simpleDate.toLocalizedPattern(),
                    "simpleDate.toPattern" to simpleDate.toPattern(),
                    "simpleDate.numberFormat" to simpleDate.numberFormat.toString(),
                    "simpleDate.DecimalFormat" to ((simpleDate.numberFormat as? DecimalFormat)?.toLocalizedPattern()
                            ?: ""),
                    "Locale" to locale.toString(),
                    "displayName" to locale.displayName
            )
            CrashesHelper.logError(e, properties)
            Date()
        }
    }

    @JvmStatic
    @TypeConverter
    fun toString(value: Date?): String {
        return if (value == null) "" else simpleDate.format(value)
    }
}
