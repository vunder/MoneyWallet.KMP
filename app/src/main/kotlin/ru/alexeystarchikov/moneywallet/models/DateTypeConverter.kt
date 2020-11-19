package ru.alexeystarchikov.moneywallet.models

import androidx.room.TypeConverter
import com.microsoft.appcenter.crashes.Crashes
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.experimental.and

object DateTypeConverter {
    private val locale = Locale.getDefault()
    private val simpleDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", locale)

    @JvmStatic
    @TypeConverter
    fun toDate(value: String?): Date {
        return try {
            if (value == null) Date() else simpleDate.parse(value)
        } catch (e: Exception) {
            val properties = hashMapOf(
                "Source" to "DateTypeConverter.toDate",
                "value" to "\"$value\"",
                "value.length" to "${value?.length}",
                "value(hex)" to bytesToHex(value?.toByteArray()),
                "simpleDate.toLocalizedPattern" to simpleDate.toLocalizedPattern(),
                "simpleDate.toPattern" to simpleDate.toPattern(),
                "simpleDate.numberFormat" to simpleDate.numberFormat.toString(),
                "simpleDate.DecimalFormat" to (simpleDate.numberFormat as? DecimalFormat)?.toLocalizedPattern(),
                "Locale" to locale.toString(),
                "displayName" to locale.displayName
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

    private val hexArray = "0123456789ABCDEF".toCharArray()

    private fun bytesToHex(bytes: ByteArray?): String {
        if (bytes == null || bytes.isEmpty())
            return ""

        val hexChars = CharArray(bytes.size * 2)
        for (j in bytes.indices) {
            val v = (bytes[j] and 0xFF.toByte()).toInt()

            hexChars[j * 2] = hexArray[v ushr 4]
            hexChars[j * 2 + 1] = hexArray[v and 0x0F]
        }
        return String(hexChars)
    }
}
