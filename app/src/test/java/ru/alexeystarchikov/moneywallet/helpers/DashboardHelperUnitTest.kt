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
        calendar[2018, 2] = 11
        val helper = DashboardHelper(mLocale, calendar.time, 0)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("05/03/2018", sdf.format(helper.weekStart!!), "Wrong week start")
        Assertions.assertEquals("12/03/2018", sdf.format(helper.weekEnd!!), "Wrong week end")
    }

    @Test
    fun rangeWeeklyBudget_en_US() {
        mLocale = Locale("en", "us")
        val calendar = Calendar.getInstance(mLocale)
        calendar[2019, 1] = 21
        val helper = DashboardHelper(mLocale, calendar.time, 0)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("17/02/2019", sdf.format(helper.weekStart!!), "Wrong week start")
        Assertions.assertEquals("24/02/2019", sdf.format(helper.weekEnd!!), "Wrong week end")
    }
}
