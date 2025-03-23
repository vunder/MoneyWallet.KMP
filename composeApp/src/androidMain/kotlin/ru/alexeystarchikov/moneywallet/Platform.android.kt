package ru.alexeystarchikov.moneywallet

import android.os.Build
import androidx.compose.runtime.remember
import com.kizitonwose.calendar.core.YearMonth
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.helpers.toDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.RELEASE} SDK ${Build.VERSION.SDK_INT}"
    override val deviceName: String = "${Build.MANUFACTURER}, ${Build.BRAND}, ${Build.MODEL}"
    override val platform: String = BuildKonfig.FLAVOR
    override fun getMonthNames(): List<String> {
        val sdf = SimpleDateFormat("LLLL", Locale.getDefault())
        val mn =
            (1..12).map {
                val date = LocalDate(YearMonth.now().year, it, 1).toDate()
                return@map sdf.format(date)
            }
        return mn
    }

    override val firstDayOfWeek: Int =
        when (val value = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek) {
            1 -> 7
            else -> value - 1
        }

    override fun getFirstDayOfWeek(locale: String): Int =
        when (val value = Calendar.getInstance(Locale(locale, locale)).firstDayOfWeek) {
            1 -> 7
            else -> value - 1
        }
}

actual fun getPlatform(): Platform = AndroidPlatform()