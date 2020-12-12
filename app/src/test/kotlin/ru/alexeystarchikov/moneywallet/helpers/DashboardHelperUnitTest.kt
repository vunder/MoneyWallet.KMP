package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.*

class DashboardHelperUnitTest {
    private lateinit var mLocale: Locale

    @Before
    fun setup() {
        mLocale = Locale("ru", "ru")
    }

    @Test
    fun rangeWeeklyBudget() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 2] = 11
        val helper = DashboardHelper(mLocale, calendar.time)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong week start", "05/03/2018", sdf.format(helper.weekStart!!))
        Assert.assertEquals("Wrong week end", "12/03/2018", sdf.format(helper.weekEnd!!))
    }

    @Test
    fun rangeWeeklyBudget_en_US() {
        mLocale = Locale("en", "us")
        val calendar = Calendar.getInstance(mLocale)
        calendar[2019, 1] = 21
        val helper = DashboardHelper(mLocale, calendar.time)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong week start", "17/02/2019", sdf.format(helper.weekStart!!))
        Assert.assertEquals("Wrong week end", "24/02/2019", sdf.format(helper.weekEnd!!))
    }
}
