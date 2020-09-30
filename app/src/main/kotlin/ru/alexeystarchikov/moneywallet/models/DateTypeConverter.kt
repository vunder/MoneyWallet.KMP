package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import com.microsoft.appcenter.crashes.Crashes
import java.text.SimpleDateFormat
import java.util.*

object DateTypeConverter {
    private val simpleDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    @JvmStatic
    @TypeConverter
    fun toDate(value: String?): Date {
        return try {
            if (value == null) Date() else simpleDate.parse(value)
        } catch (e: Exception) {
            val properties = hashMapOf(
                    "Source" to "DateTypeConverter.toDate",
                    "value" to "\"$value\"",
                    "simpleDate.toLocalizedPattern" to simpleDate.toLocalizedPattern(),
                    "simpleDate.toPattern" to simpleDate.toPattern(),
                    "Locale" to Locale.getDefault().toString(),
                    "displayName" to Locale.getDefault().displayName
            )
            Crashes.trackError(e, properties, null)
            Date()
        }
    }

    @JvmStatic
    @TypeConverter
    fun toString(value: Date?): String {
        return if (value == null) "" else simpleDate.format(value)
    }
}