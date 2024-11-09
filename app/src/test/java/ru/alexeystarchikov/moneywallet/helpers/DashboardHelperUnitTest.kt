package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Calendar
import java.util.Locale

class DashboardHelperUnitTest {
    private lateinit var mLocale: Locale
    private val sdf = LocalDateTime.Format {
        dayOfMonth()
        char('/')
        monthNumber()
        char('/')
        year()
    }

    @BeforeEach
    fun setup() {
        mLocale = Locale("ru", "ru")
    }

    @Test
    fun rangeWeeklyBudget() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2018, 3, 11, 0, 0), Calendar.JANUARY)
        Assertions.assertEquals("05/03/2018", sdf.format(helper.weekStart!!), "Wrong week start")
        Assertions.assertEquals("12/03/2018", sdf.format(helper.weekEnd!!), "Wrong week end")
    }

    @Test
    fun rangeWeeklyBudget_en_US() {
        mLocale = Locale("en", "us")
        val helper = DashboardHelper(mLocale, LocalDateTime(2019, 2, 21, 0, 0), Calendar.JANUARY)
        Assertions.assertEquals("17/02/2019", sdf.format(helper.weekStart!!), "Wrong week start")
        Assertions.assertEquals("24/02/2019", sdf.format(helper.weekEnd!!), "Wrong week end")
    }

    @Test
    fun `Yearly range for Jan fiscal month and current date is in Feb`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2024, 2, 21, 0, 0), Calendar.JANUARY)
        Assertions.assertEquals("01/01/2024", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/01/2025", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Jan fiscal month and current date is in Nov`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2023, 11, 7, 0, 0), Calendar.JANUARY)
        Assertions.assertEquals("01/01/2023", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/01/2024", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Jan`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2024, 1, 17, 0, 0), Calendar.APRIL)
        Assertions.assertEquals("01/04/2023", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/04/2024", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Jun`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2024, 6, 17, 0, 0), Calendar.APRIL)
        Assertions.assertEquals("01/04/2024", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/04/2025", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Nov`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2024, 11, 17, 0, 0), Calendar.APRIL)
        Assertions.assertEquals("01/04/2024", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/04/2025", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Dec fiscal month and current date is in Nov`() {
        val helper = DashboardHelper(mLocale, LocalDateTime(2024, 11, 17, 0, 0), Calendar.DECEMBER)
        Assertions.assertEquals("01/12/2023", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/12/2024", sdf.format(helper.yearEnd!!), "Wrong year end")
    }
}
