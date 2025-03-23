package ru.alexeystarchikov.moneywallet

import com.kizitonwose.calendar.core.YearMonth
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.helpers.toDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
    override val deviceName: String = "?"
    override val platform: String =
        "${System.getProperty("os.name")} ${System.getProperty("os.version")} ${System.getProperty("os.arch")}\n" +
                "java.vm.name=${System.getProperty("java.vm.name")} java.vm.version=${
                    System.getProperty(
                        "java.vm.version"
                    )
                } java.runtime.version=${System.getProperty("java.runtime.version")}"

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

actual fun getPlatform(): Platform = JVMPlatform()