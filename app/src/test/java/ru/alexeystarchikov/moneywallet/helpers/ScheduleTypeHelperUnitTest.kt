package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.text.SimpleDateFormat
import java.util.*

class ScheduleTypeHelperUnitTest {
    private lateinit var mLocale: Locale
    private lateinit var sdf: SimpleDateFormat

    @BeforeEach
    fun setup() {
        mLocale = Locale("ru", "ru")
        sdf = SimpleDateFormat("dd.MM.yyyy")
    }

    @Test
    fun getNextPayDate_EveryDay() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 11] = 2
        var date: Date = ScheduleType.EveryDay.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("02.12.2017", sdf.format(date))
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("03.12.2017", sdf.format(date))
        calendar[2017, 11] = 31
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryDay_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 11] = 2
        var date: Date = ScheduleType.EveryDay.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("04.12.2017", sdf.format(date))
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("04.12.2017", sdf.format(date))
        calendar[2017, 11] = 31
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 11] = 2
        var date: Date = ScheduleType.EveryNDays.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            3,
            false,
            mLocale
        )
        Assertions.assertEquals("02.12.2017", sdf.format(date))
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            false,
            mLocale
        )
        Assertions.assertEquals("05.12.2017", sdf.format(date))
        calendar[2017, 11] = 29
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            13,
            false,
            mLocale
        )
        Assertions.assertEquals("11.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNDays_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 11] = 2
        var date: Date = ScheduleType.EveryNDays.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            3,
            true,
            mLocale
        )
        Assertions.assertEquals("04.12.2017", sdf.format(date))
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            true,
            mLocale
        )
        Assertions.assertEquals("05.12.2017", sdf.format(date))
        calendar[2017, 11] = 29
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            13,
            true,
            mLocale
        )
        Assertions.assertEquals("11.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryWeek() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 11] = 2
        var date: Date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("02.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("09.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            2,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("16.12.2017", sdf.format(date))
        calendar[2017, 11] = 31
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("07.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryWeek_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 11] = 2
        var date: Date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("04.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("11.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            2,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("18.12.2017", sdf.format(date))
        calendar[2017, 11] = 31
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("08.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNWeeks() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            3,
            false,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            false,
            mLocale
        )
        Assertions.assertEquals("22.02.2018", sdf.format(date))
        calendar[2018, 1] = 13
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            2,
            false,
            mLocale
        )
        Assertions.assertEquals("27.02.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNWeeks_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            3,
            true,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            true,
            mLocale
        )
        Assertions.assertEquals("22.02.2018", sdf.format(date))
        calendar[2018, 1] = 13
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            2,
            true,
            mLocale
        )
        Assertions.assertEquals("27.02.2018", sdf.format(date))
    }

    @ParameterizedTest
    @EnumSource(value = ScheduleType::class, names = ["EveryMonth", "AccountInterest"])
    fun getNextPayDate_EveryMonth(scheduleType: ScheduleType) {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = scheduleType.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
        calendar[2018, 0] = 31
        date = scheduleType.getNextPayDate(
            calendar.time,
            calendar.time,
            3,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("30.04.2018", sdf.format(date))
    }

    @ParameterizedTest
    @EnumSource(value = ScheduleType::class, names = ["EveryMonth", "AccountInterest"])
    fun getNextPayDate_EveryMonth_BusinessDays(scheduleType: ScheduleType) {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = scheduleType.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
        calendar[2018, 0] = 31
        date = scheduleType.getNextPayDate(
            calendar.time,
            calendar.time,
            3,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNMonths() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            3,
            false,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            false,
            mLocale
        )
        Assertions.assertEquals("01.05.2018", sdf.format(date))
        calendar[2018, 0] = 31
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            false,
            mLocale
        )
        Assertions.assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNMonths_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            3,
            true,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            true,
            mLocale
        )
        Assertions.assertEquals("01.05.2018", sdf.format(date))
        calendar[2018, 0] = 31
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            3,
            true,
            mLocale
        )
        Assertions.assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_LastDayOfEveryMonth() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("31.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_LastDayOfEveryMonth_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("30.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryYear() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryYear.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryYear.getNextPayDate(
            calendar.time,
            calendar.time,
            2,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.02.2020", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryYear_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryYear.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryYear.getNextPayDate(
            calendar.time,
            calendar.time,
            2,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("03.02.2020", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryDaysOfWeek() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("02.02.2018", sdf.format(date))

        //Sat, Sun
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            65,
            false,
            mLocale
        )
        Assertions.assertEquals("03.02.2018", sdf.format(date))

        //Tue, Wed
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            12,
            false,
            mLocale
        )
        Assertions.assertEquals("06.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            12,
            false,
            mLocale
        )
        Assertions.assertEquals("06.02.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryDaysOfWeek_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("02.02.2018", sdf.format(date))

        //Sat, Sun
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            65,
            true,
            mLocale
        )
        Assertions.assertEquals("05.02.2018", sdf.format(date))

        //Tue, Wed
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            12,
            true,
            mLocale
        )
        Assertions.assertEquals("06.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            12,
            true,
            mLocale
        )
        Assertions.assertEquals("06.02.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
        calendar[2018, 1] = 28
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
        calendar[2018, 1] = 28
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FirstWeek() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            6,
            false,
            mLocale
        )
        Assertions.assertEquals("03.03.2018", sdf.format(date))

        //Sun
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            0,
            false,
            mLocale
        )
        Assertions.assertEquals("04.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            0,
            false,
            mLocale
        )
        Assertions.assertEquals("04.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FirstWeek_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            6,
            true,
            mLocale
        )
        Assertions.assertEquals("05.03.2018", sdf.format(date))

        //Sun
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            0,
            true,
            mLocale
        )
        Assertions.assertEquals("05.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            0,
            true,
            mLocale
        )
        Assertions.assertEquals("05.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_SecondWeek() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (1 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("10.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (1 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("08.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (1 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("08.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_SecondWeek_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (1 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("12.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (1 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("08.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (1 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("08.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_ThirdWeek() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (2 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("17.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (2 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("15.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (2 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("15.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_ThirdWeek_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (2 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("19.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (2 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("15.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (2 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("15.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FourthWeek() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (3 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("24.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (3 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (3 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("22.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FourthWeek_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (3 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("26.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (3 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (3 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("22.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_LastWeek() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (4 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("31.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (4 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (4 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("29.03.2018", sdf.format(date))

        //Tue
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (2 + (4 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("27.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (2 + (4 shl 8)),
            false,
            mLocale
        )
        Assertions.assertEquals("27.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_LastWeek_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1

        //Sat
        var date: Date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (6 + (4 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("02.04.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (4 + (4 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (4 + (4 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("29.03.2018", sdf.format(date))

        //Tue
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            (2 + (4 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("27.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            (2 + (4 shl 8)),
            true,
            mLocale
        )
        Assertions.assertEquals("27.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryFirstBankingDayOfMonth() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
        calendar[2018, 2] = 2
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("02.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryFirstBankingDayOfMonth_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("01.03.2018", sdf.format(date))
        calendar[2018, 2] = 2
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("02.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryLastBankingDayOfMonth() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("30.03.2018", sdf.format(date))
        calendar[2018, 2] = 2
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("30.04.2018", sdf.format(date))
        calendar[2018, 4] = 2
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            false,
            mLocale
        )
        Assertions.assertEquals("29.06.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryLastBankingDayOfMonth_BusinessDays() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 1] = 1
        var date: Date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            0,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("30.03.2018", sdf.format(date))
        calendar[2018, 2] = 2
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("30.04.2018", sdf.format(date))
        calendar[2018, 4] = 2
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar.time,
            calendar.time,
            1,
            null,
            true,
            mLocale
        )
        Assertions.assertEquals("29.06.2018", sdf.format(date))
    }
}
