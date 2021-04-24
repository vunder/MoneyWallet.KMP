package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

object DateTypeConverter {
    private val df = TL()

    private class TL : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat {
            return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        }
    }

    @JvmStatic
    @TypeConverter
    fun toDate(value: String?): Date {
        val sdf = df.get()!!
        return try {
            if (value == null) Date() else sdf.parse(value)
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
                    "value" to (value ?: ""),
                    "value.length" to "${value?.length}",
                    "value(hex)" to hexValue,
                    "simpleDate.toLocalizedPattern" to sdf.toLocalizedPattern(),
                    "simpleDate.toPattern" to sdf.toPattern(),
                    "simpleDate.numberFormat" to sdf.numberFormat.toString(),
                    "simpleDate.DecimalFormat" to ((sdf.numberFormat as? DecimalFormat)?.toLocalizedPattern()
                            ?: ""),
                    "Locale" to Locale.getDefault().toString(),
                    "displayName" to Locale.getDefault().displayName
            )
            CrashesHelper.logError(e, properties)
            Date()
        }
    }

    @JvmStatic
    @TypeConverter
    fun toString(value: Date?): String {
        return if (value == null) "" else df.get()!!.format(value)
    }
}
