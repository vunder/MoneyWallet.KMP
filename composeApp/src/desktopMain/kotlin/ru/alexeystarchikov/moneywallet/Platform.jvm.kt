package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import java.text.DateFormat
import java.text.DateFormatSymbols
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
    override val deviceName: String = "?"
    override val platform: String = buildString {
        append(System.getProperty("os.name"))
        append(' ')
        append(System.getProperty("os.version"))
        append(' ')
        append(System.getProperty("os.arch"))
        appendLine()
        append("java.vm.name=${System.getProperty("java.vm.name")}")
        append(' ')
        append("java.vm.version=${System.getProperty("java.vm.version")}")
        append(' ')
        append("java.runtime.version=${System.getProperty("java.runtime.version")}")
    }
    override val isDebug: Boolean
        get() = false

    override val language: String
        get() = Locale.getDefault().language
    override val country: String
        get() = Locale.getDefault().country

    override fun getShortWeekNames(): List<String> {
        val sdf = SimpleDateFormat("E", Locale.getDefault())
        val calendar = Calendar.getInstance(Locale.getDefault())
        val mn = ((Calendar.MONDAY..Calendar.SATURDAY) + Calendar.SUNDAY).map {
            calendar[Calendar.DAY_OF_WEEK] = it
            return@map sdf.format(calendar.time)
        }
        return mn
    }

    override fun getWeekNames(): List<String> {
        val dfs = DateFormatSymbols.getInstance(Locale.getDefault())
        val weekDays = dfs.weekdays
        return weekDays.slice(2..<weekDays.size) + weekDays[1]
    }

    override fun getShortMonthNames(): List<String> {
        val sdf = SimpleDateFormat("LLL", Locale.getDefault())
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar[Calendar.DAY_OF_MONTH] = 1
        val mn = (1..12).map {
            calendar[Calendar.MONTH] = it - 1
            return@map sdf.format(calendar.time)
        }
        return mn
    }

    override fun getMonthNames(): List<String> {
        val sdf = SimpleDateFormat("LLLL", Locale.getDefault())
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar[Calendar.DAY_OF_MONTH] = 1
        val mn = (1..12).map {
            calendar[Calendar.MONTH] = it - 1
            return@map sdf.format(calendar.time)
        }
        return mn
    }

    override val decimalSeparator: String
        get() = DecimalFormatSymbols.getInstance().decimalSeparator.toString()
    override val groupingSeparator: String
        get() = DecimalFormatSymbols.getInstance().groupingSeparator.toString()

    //    override val dateFormat: String
//        get() = (SimpleDateFormat.getDateInstance() as SimpleDateFormat).toPattern()
//    override val dateTimeFormat: String
//        get() = (SimpleDateFormat.getDateTimeInstance() as SimpleDateFormat).toPattern()
    override val shortDateFormat: String
        get() = (SimpleDateFormat.getDateInstance(DateFormat.SHORT) as SimpleDateFormat).toPattern()
    override val shortTimeFormat: String
        get() = (SimpleDateFormat.getTimeInstance(DateFormat.SHORT) as SimpleDateFormat).toPattern()
            .replace('h', 'H') // Replace "h" which is localized hour
            .replace("a", "") // Get rid of "a" which is localized

    override val firstDayOfWeek: Int
        get() =
            when (val value = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek) {
                1 -> 7
                else -> value - 1
            }

    override fun getFirstDayOfWeek(locale: String): Int {
        val localeInstance = locale.split('-').let {
            if (it.size > 1)
                Locale(it[0], it[1])
            else
                Locale(it[0])
        }
        return when (val value = Calendar.getInstance(localeInstance).firstDayOfWeek) {
            1 -> 7
            else -> value - 1
        }
    }

    override val timeZoneSeconds: Int
        get() = TimeZone.getDefault().rawOffset / 1000

    override fun formatNumber(value: Float, digits: Int?): String {
        val numberFormat = NumberFormat.getInstance()
        if (digits != null) {
            numberFormat.minimumFractionDigits = digits
            numberFormat.maximumFractionDigits = digits
        }
        return numberFormat.format(value)
    }

    override fun formatNumber(value: Double, digits: Int?): String {
        val numberFormat = NumberFormat.getInstance()
        if (digits != null) {
            numberFormat.minimumFractionDigits = digits
            numberFormat.maximumFractionDigits = digits
        }
        return numberFormat.format(value)
    }

    override fun formatNumber(
        value: Double,
        decimalSeparator: Char,
        groupingSeparator: Char
    ): String {
        return getNumberFormatter(decimalSeparator, groupingSeparator).format(value)
    }

    override fun getNumberFormatter(
        decimalSeparator: Char,
        groupingSeparator: Char
    ): NumberFormatter = object : NumberFormatter {
        private val symbols = DecimalFormatSymbols(Locale.getDefault()).apply {
            this.decimalSeparator = decimalSeparator
            this.groupingSeparator = groupingSeparator
        }
        private val format = DecimalFormat(DecimalFormat().toPattern(), symbols)

        override fun format(value: Double): String {
            return format.format(value)
        }
    }

    @Composable
    override fun isPortrait(): Boolean {
        val configuration = LocalWindowInfo.current
        return configuration.containerSize.height > configuration.containerSize.width
    }
}

actual fun getPlatform(): Platform = JVMPlatform()