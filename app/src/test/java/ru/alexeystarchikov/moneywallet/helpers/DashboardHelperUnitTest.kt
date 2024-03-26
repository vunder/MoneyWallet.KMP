package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*
import java.text.SimpleDateFormat
import java.util.*

class DashboardHelperUnitTest {
    private lateinit var mLocale: Locale

    @BeforeEach
    fun setup() {
        mLocale = Locale("ru", "ru")
    }

    @Test
    fun rangeWeeklyBudget() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, Calendar.MARCH] = 11
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.JANUARY)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("05/03/2018", sdf.format(helper.weekStart!!), "Wrong week start")
        Assertions.assertEquals("12/03/2018", sdf.format(helper.weekEnd!!), "Wrong week end")
    }

    @Test
    fun rangeWeeklyBudget_en_US() {
        mLocale = Locale("en", "us")
        val calendar = Calendar.getInstance(mLocale)
        calendar[2019, Calendar.FEBRUARY] = 21
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.JANUARY)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("17/02/2019", sdf.format(helper.weekStart!!), "Wrong week start")
        Assertions.assertEquals("24/02/2019", sdf.format(helper.weekEnd!!), "Wrong week end")
    }

    @Test
    fun `Yearly range for Jan fiscal month and current date is in Feb`() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2024, Calendar.FEBRUARY] = 21
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.JANUARY)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/01/2024", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/01/2025", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Jan fiscal month and current date is in Nov`() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2023, Calendar.NOVEMBER] = 7
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.JANUARY)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/01/2023", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/01/2024", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Jan`() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2024, Calendar.JANUARY] = 17
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.APRIL)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/04/2023", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/04/2024", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Jun`() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2024, Calendar.JUNE] = 17
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.APRIL)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/04/2024", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/04/2025", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Apr fiscal month and current date is in Nov`() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2024, Calendar.NOVEMBER] = 17
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.APRIL)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/04/2024", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/04/2025", sdf.format(helper.yearEnd!!), "Wrong year end")
    }

    @Test
    fun `Yearly range for Dec fiscal month and current date is in Nov`() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2024, Calendar.NOVEMBER] = 17
        val helper = DashboardHelper(mLocale, calendar.time, Calendar.DECEMBER)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/12/2023", sdf.format(helper.yearStart!!), "Wrong year start")
        Assertions.assertEquals("01/12/2024", sdf.format(helper.yearEnd!!), "Wrong year end")
    }
}
