package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import kotlin.test.*

class ScheduleTypeHelperUnitTest {
    private val sdf = LocalDateTime.Format {
        day()
        char('.')
        monthNumber()
        char('.')
        year()
    }

    @Test
    fun getNextPayDate_EveryDay() {
        var calendar = LocalDateTime(2017, 12, 2, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("02.12.2017", sdf.format(date))
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("03.12.2017", sdf.format(date))

        calendar = LocalDateTime(2017, 12, 31, 0, 0)
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("01.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryDay_BusinessDays() {
        var calendar = LocalDateTime(2017, 12, 2, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("04.12.2017", sdf.format(date))
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("04.12.2017", sdf.format(date))
        calendar = LocalDateTime(2017, 12, 31, 0, 0)
        date = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("01.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNDays() {
        var calendar = LocalDateTime(2017, 12, 2, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryNDays.getNextPayDate(
            calendar,
            calendar,
            0,
            3,
            false
        )
        assertEquals("02.12.2017", sdf.format(date))
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            false
        )
        assertEquals("05.12.2017", sdf.format(date))
        calendar = LocalDateTime(2017, 12, 29, 0, 0)
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar,
            calendar,
            1,
            13,
            false
        )
        assertEquals("11.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNDays_BusinessDays() {
        var calendar = LocalDateTime(2017, 12, 2, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryNDays.getNextPayDate(
            calendar,
            calendar,
            0,
            3,
            true
        )
        assertEquals("04.12.2017", sdf.format(date))
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            true
        )
        assertEquals("05.12.2017", sdf.format(date))
        calendar = LocalDateTime(2017, 12, 29, 0, 0)
        date = ScheduleType.EveryNDays.getNextPayDate(
            calendar,
            calendar,
            1,
            13,
            true
        )
        assertEquals("11.01.2018", sdf.format(date))
    }

    @Test
    fun `working days only series do not stop on a Friday at the end of a month`() {
        val friday = LocalDateTime(2027, 1, 29, 0, 0)
        val monday = LocalDateTime(2027, 2, 1, 0, 0)
        // Friday and Saturday
        val fridayAndSaturday = 0b1100000

        listOf(
            ScheduleType.EveryNDays to 1,
            ScheduleType.EveryNDays to 2,
            ScheduleType.EveryDaysOfWeek to fridayAndSaturday
        ).forEach { (type, period) ->
            assertEquals(monday, type.getNextPayDate(friday, friday, 1, period, true, now = friday), "$type $period")
        }
    }

    @Test
    fun getNextPayDate_EveryWeek() {
        var calendar = LocalDateTime(2017, 12, 2, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("02.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("09.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            2,
            null,
            false
        )
        assertEquals("16.12.2017", sdf.format(date))
        calendar = LocalDateTime(2017, 12, 31, 0, 0)
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("07.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryWeek_BusinessDays() {
        var calendar = LocalDateTime(2017, 12, 2, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("04.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("11.12.2017", sdf.format(date))
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            2,
            null,
            true
        )
        assertEquals("18.12.2017", sdf.format(date))
        calendar = LocalDateTime(2017, 12, 31, 0, 0)
        date = ScheduleType.EveryWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("08.01.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNWeeks() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar,
            calendar,
            0,
            3,
            false
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            false
        )
        assertEquals("22.02.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 2, 13, 0, 0)
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar,
            calendar,
            1,
            2,
            false
        )
        assertEquals("27.02.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNWeeks_BusinessDays() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar,
            calendar,
            0,
            3,
            true
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            true
        )
        assertEquals("22.02.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 2, 13, 0, 0)
        date = ScheduleType.EveryNWeeks.getNextPayDate(
            calendar,
            calendar,
            1,
            2,
            true
        )
        assertEquals("27.02.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryMonth_EveryMonth() {
        val scheduleType = ScheduleType.EveryMonth
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = scheduleType.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 1, 31, 0, 0)
        date = scheduleType.getNextPayDate(
            calendar,
            calendar,
            3,
            null,
            false
        )
        assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryMonth_AccountInterest() {
        val scheduleType = ScheduleType.AccountInterest
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = scheduleType.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 1, 31, 0, 0)
        date = scheduleType.getNextPayDate(
            calendar,
            calendar,
            3,
            null,
            false
        )
        assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryMonth_BusinessDays_EveryMonth() {
        val scheduleType = ScheduleType.EveryMonth
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = scheduleType.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 1, 31, 0, 0)
        date = scheduleType.getNextPayDate(
            calendar,
            calendar,
            3,
            null,
            true
        )
        assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryMonth_BusinessDays_AccountInterest() {
        val scheduleType = ScheduleType.AccountInterest
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = scheduleType.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 1, 31, 0, 0)
        date = scheduleType.getNextPayDate(
            calendar,
            calendar,
            3,
            null,
            true
        )
        assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNMonths() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryNMonths.getNextPayDate(
            calendar,
            calendar,
            0,
            3,
            false
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            false
        )
        assertEquals("01.05.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 1, 31, 0, 0)
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            false
        )
        assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryNMonths_BusinessDays() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryNMonths.getNextPayDate(
            calendar,
            calendar,
            0,
            3,
            true
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            true
        )
        assertEquals("01.05.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 1, 31, 0, 0)
        date = ScheduleType.EveryNMonths.getNextPayDate(
            calendar,
            calendar,
            1,
            3,
            true
        )
        assertEquals("30.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_LastDayOfEveryMonth() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("31.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_LastDayOfEveryMonth_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.LastDayOfEveryMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("30.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryYear() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryYear.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryYear.getNextPayDate(
            calendar,
            calendar,
            2,
            null,
            false
        )
        assertEquals("01.02.2020", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryYear_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryYear.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryYear.getNextPayDate(
            calendar,
            calendar,
            2,
            null,
            true
        )
        assertEquals("03.02.2020", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryDaysOfWeek() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("02.02.2018", sdf.format(date))

        //Sat, Sun
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            65,
            false
        )
        assertEquals("03.02.2018", sdf.format(date))

        //Tue, Wed
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            12,
            false
        )
        assertEquals("06.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            12,
            false
        )
        assertEquals("06.02.2018", sdf.format(date))
    }

    @Test
    fun `getNextPayDate for EveryDaysOfWeek of mon-fr`() {
        // Monday, Sept 1, 2025
        val repeatPeriod = 2 + 4 + 8 + 16 + 32 // 1, 2, 3, 4, 5
        val calendar = LocalDateTime(2025, 9, 1, 0, 0)

        // Monday -> Tuesday
        var date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            repeatPeriod,
            false
        )
        assertEquals("02.09.2025", sdf.format(date))

        // Tuesday -> Wednesday
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            date,
            date,
            1,
            repeatPeriod,
            false
        )
        assertEquals("03.09.2025", sdf.format(date))

        // Wednesday -> Thursday
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            date,
            date,
            1,
            repeatPeriod,
            false
        )
        assertEquals("04.09.2025", sdf.format(date))

        // Thursday -> Friday
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            date,
            date,
            1,
            repeatPeriod,
            false
        )
        assertEquals("05.09.2025", sdf.format(date))

        // Friday -> Monday
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            date,
            date,
            1,
            repeatPeriod,
            false
        )
        assertEquals("08.09.2025", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryDaysOfWeek_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("02.02.2018", sdf.format(date))

        //Sat, Sun
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            65,
            true
        )
        assertEquals("05.02.2018", sdf.format(date))

        //Tue, Wed
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            0,
            12,
            true
        )
        assertEquals("06.02.2018", sdf.format(date))
        date = ScheduleType.EveryDaysOfWeek.getNextPayDate(
            calendar,
            calendar,
            1,
            12,
            true
        )
        assertEquals("06.02.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date: LocalDateTime = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 2, 28, 0, 0)
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("01.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_BusinessDays() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 2, 28, 0, 0)
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("01.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FirstWeek() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            6,
            false
        )
        assertEquals("03.03.2018", sdf.format(date))

        //Sun
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            0,
            false
        )
        assertEquals("04.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            0,
            false
        )
        assertEquals("04.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FirstWeek_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            6,
            true
        )
        assertEquals("05.03.2018", sdf.format(date))

        //Sun
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            0,
            true
        )
        assertEquals("05.02.2018", sdf.format(date))
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            0,
            true
        )
        assertEquals("05.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_SecondWeek() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (1 shl 8)),
            false
        )
        assertEquals("10.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (1 shl 8)),
            false
        )
        assertEquals("08.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (1 shl 8)),
            false
        )
        assertEquals("08.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_SecondWeek_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (1 shl 8)),
            true
        )
        assertEquals("12.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (1 shl 8)),
            true
        )
        assertEquals("08.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (1 shl 8)),
            true
        )
        assertEquals("08.03.2018", sdf.format(date))
    }

    @Test
    fun `getNextPayDate on Nth weekday of month returns its Nth occurrence`() {
        // March 2018 starts on Thursday, July 2018 on Sunday, October 2018 on Monday
        val expected = listOf(
            Triple(LocalDateTime(2018, 3, 1, 0, 0), 2 + (1 shl 8), "13.03.2018"), // second Tue
            Triple(LocalDateTime(2018, 3, 1, 0, 0), 2 + (2 shl 8), "20.03.2018"), // third Tue
            Triple(LocalDateTime(2018, 3, 1, 0, 0), 2 + (3 shl 8), "27.03.2018"), // fourth Tue
            Triple(LocalDateTime(2018, 3, 1, 0, 0), 0 + (1 shl 8), "11.03.2018"), // second Sun
            Triple(LocalDateTime(2018, 7, 1, 0, 0), 1 + (1 shl 8), "09.07.2018"), // second Mon
            Triple(LocalDateTime(2018, 7, 1, 0, 0), 0 + (1 shl 8), "08.07.2018"), // second Sun
            Triple(LocalDateTime(2018, 10, 1, 0, 0), 1 + (1 shl 8), "08.10.2018"), // second Mon
            Triple(LocalDateTime(2018, 10, 1, 0, 0), 0 + (3 shl 8), "28.10.2018"), // fourth Sun
        )
        expected.forEach { (start, period, date) ->
            val actual = ScheduleType.EverySomeDayOfWeekOfMonth
                .getNextPayDate(start, start, 0, period, false)
            assertEquals(date, sdf.format(actual), "period $period from $start")
        }
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_ThirdWeek() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (2 shl 8)),
            false
        )
        assertEquals("17.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (2 shl 8)),
            false
        )
        assertEquals("15.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (2 shl 8)),
            false
        )
        assertEquals("15.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_ThirdWeek_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (2 shl 8)),
            true
        )
        assertEquals("19.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (2 shl 8)),
            true
        )
        assertEquals("15.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (2 shl 8)),
            true
        )
        assertEquals("15.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FourthWeek() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (3 shl 8)),
            false
        )
        assertEquals("24.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (3 shl 8)),
            false
        )
        assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (3 shl 8)),
            false
        )
        assertEquals("22.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_FourthWeek_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (3 shl 8)),
            true
        )
        assertEquals("26.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (3 shl 8)),
            true
        )
        assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (3 shl 8)),
            true
        )
        assertEquals("22.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_LastWeek() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (4 shl 8)),
            false
        )
        assertEquals("31.03.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (4 shl 8)),
            false
        )
        assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (4 shl 8)),
            false
        )
        assertEquals("29.03.2018", sdf.format(date))

        //Tue
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (2 + (4 shl 8)),
            false
        )
        assertEquals("27.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (2 + (4 shl 8)),
            false
        )
        assertEquals("27.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EverySomeDayOfWeekOfMonth_LastWeek_BusinessDays() {
        val calendar = LocalDateTime(2018, 2, 1, 0, 0)

        //Sat
        var date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (6 + (4 shl 8)),
            true
        )
        assertEquals("02.04.2018", sdf.format(date))

        //Thu
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (4 + (4 shl 8)),
            true
        )
        assertEquals("22.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (4 + (4 shl 8)),
            true
        )
        assertEquals("29.03.2018", sdf.format(date))

        //Tue
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            (2 + (4 shl 8)),
            true
        )
        assertEquals("27.02.2018", sdf.format(date), "not payed")
        date = ScheduleType.EverySomeDayOfWeekOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            (2 + (4 shl 8)),
            true
        )
        assertEquals("27.03.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryFirstBankingDayOfMonth() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 3, 2, 0, 0)
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("02.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryFirstBankingDayOfMonth_BusinessDays() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("01.02.2018", sdf.format(date))
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("01.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 3, 2, 0, 0)
        date = ScheduleType.EveryFirstBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("02.04.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryLastBankingDayOfMonth() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            false
        )
        assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("30.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 3, 2, 0, 0)
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("30.04.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 5, 2, 0, 0)
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            false
        )
        assertEquals("29.06.2018", sdf.format(date))
    }

    @Test
    fun getNextPayDate_EveryLastBankingDayOfMonth_BusinessDays() {
        var calendar = LocalDateTime(2018, 2, 1, 0, 0)
        var date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            0,
            null,
            true
        )
        assertEquals("28.02.2018", sdf.format(date))
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("30.03.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 3, 2, 0, 0)
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("30.04.2018", sdf.format(date))
        calendar = LocalDateTime(2018, 5, 2, 0, 0)
        date = ScheduleType.EveryLastBankingDayOfMonth.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("29.06.2018", sdf.format(date))
    }

    @Test
    fun `getNextPayDate on EveryDate with BusinessDays allow to jump to next month`() {
        val calendar = LocalDateTime(2025, 11, 28, 0, 0)
        val date = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals("01.12.2025", sdf.format(date))
    }

    @Test
    fun `getNextPayDate on EveryDate with BusinessDays allow to jump to next month when date is behind current date`() {
        var calendar = currentLocalDateTime().date.plus(3, DateTimeUnit.MONTH).atTime(0, 0)
        while (calendar.dayOfWeek != DayOfWeek.FRIDAY)
            calendar = calendar.date.plus(1, DateTimeUnit.DAY).atTime(calendar.time)

        val date = ScheduleType.EveryDay.getNextPayDate(
            calendar,
            calendar,
            1,
            null,
            true
        )
        assertEquals(calendar.date.plus(3, DateTimeUnit.DAY).toString(), date.date.toString())
    }
}
