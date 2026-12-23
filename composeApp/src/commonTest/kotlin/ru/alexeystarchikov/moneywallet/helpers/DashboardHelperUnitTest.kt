package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.format.char
import kotlin.test.*

class DashboardHelperUnitTest {
    private lateinit var mLocale: String
    private val sdf = LocalDateTime.Format {
        day()
        char('/')
        monthNumber()
        char('/')
        year()
    }

    @BeforeTest
    fun setup() {
        mLocale = "ru-ru"
    }

    @Test
    fun rangeWeeklyBudget() {
        val helper =
            DashboardHelper(mLocale, LocalDateTime(2018, 3, 11, 0, 0), Month.JANUARY.ordinal)
        assertEquals("05/03/2018", sdf.format(helper.weekStart), "Wrong week start")
        assertEquals("12/03/2018", sdf.format(helper.weekEnd), "Wrong week end")
    }

    @Test
    fun rangeWeeklyBudget_en_US() {
        mLocale = "en-us"
        val helper =
            DashboardHelper(mLocale, LocalDateTime(2019, 2, 21, 0, 0), Month.JANUARY.ordinal)
        assertEquals("17/02/2019", sdf.format(helper.weekStart), "Wrong week start")
        assertEquals("24/02/2019", sdf.format(helper.weekEnd), "Wrong week end")
    }

    @Test
    fun `Sunday-first week should start on Sunday for every day of the week`() {
        (20..26).forEach { day ->
            val helper =
                DashboardHelper("en-us", LocalDateTime(2026, 12, day, 15, 30), Month.JANUARY.ordinal)
            assertEquals(LocalDateTime(2026, 12, 20, 0, 0), helper.weekStart, "Week start on $day")
            assertEquals(LocalDateTime(2026, 12, 27, 0, 0), helper.weekEnd, "Week end on $day")
        }
    }

    @Test
    fun `Yearly range for Jan fiscal month and current date is in Feb`() {
        val helper =
            DashboardHelper(mLocale, LocalDateTime(2024, 2, 21, 0, 0), Month.JANUARY.ordinal)
        assertEquals("01/01/2024", sdf.format(helper.yearStart), "Wrong year start")
        assertEquals("01/01/2025", sdf.format(helper.yearEnd), "Wrong year end")
    }

    @Test
    fun `Yearly range for Jan fiscal month and current date is in Nov`() {
        val helper =
            DashboardHelper(mLocale, LocalDateTime(2023, 11, 7, 0, 0), Month.JANUARY.ordinal)
        assertEquals("01/01/2023", sdf.format(helper.yearStart), "Wrong year start")
        assertEquals("01/01/2024", sdf.format(helper.yearEnd), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Jan`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2024, 1, 17, 0, 0), Month.APRIL.ordinal)
        assertEquals("01/04/2023", sdf.format(helper.yearStart), "Wrong year start")
        assertEquals("01/04/2024", sdf.format(helper.yearEnd), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Jun`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2024, 6, 17, 0, 0), Month.APRIL.ordinal)
        assertEquals("01/04/2024", sdf.format(helper.yearStart), "Wrong year start")
        assertEquals("01/04/2025", sdf.format(helper.yearEnd), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Nov`() {
        val helper =
            DashboardHelper(mLocale, LocalDateTime(2024, 11, 17, 0, 0), Month.APRIL.ordinal)
        assertEquals("01/04/2024", sdf.format(helper.yearStart), "Wrong year start")
        assertEquals("01/04/2025", sdf.format(helper.yearEnd), "Wrong year end")
    }

    @Test
    fun `Yearly range for Dec fiscal month and current date is in Nov`() {
        val helper =
            DashboardHelper(mLocale, LocalDateTime(2024, 11, 17, 0, 0), Month.DECEMBER.ordinal)
        assertEquals("01/12/2023", sdf.format(helper.yearStart), "Wrong year start")
        assertEquals("01/12/2024", sdf.format(helper.yearEnd), "Wrong year end")
    }
}
