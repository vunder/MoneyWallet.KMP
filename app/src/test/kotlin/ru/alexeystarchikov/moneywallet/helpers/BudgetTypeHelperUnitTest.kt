package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import ru.alexeystarchikov.moneywallet.models.BudgetType
import java.text.SimpleDateFormat
import java.util.*

class BudgetTypeHelperUnitTest {
    private var mLocale: Locale? = null

    @Before
    fun setup() {
        mLocale = Locale("ru", "ru")
    }

    @Test
    fun rangeWeeklyBudget() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2018, 2] = 11
        val helper = BudgetTypeHelper(BudgetType.Weekly, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "05/03/2018", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "12/03/2018", sdf.format(helper.dateEnd))
        Assert.assertEquals("Wrong budget end date", "11/03/2018", sdf.format(helper.budgetDateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_1_6() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 1, 6, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "09/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "15/10/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_1_4() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 1, 4, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "09/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "13/10/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_4_1() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 4, 1, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "12/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "17/10/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_3_1() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "11/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "17/10/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_09Oct2017_3_1() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 9
        val helper = BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "04/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "10/10/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_09Oct2017_5_3() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 9
        val helper = BudgetTypeHelper(BudgetType.Weekly, 5, 3, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "06/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "12/10/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Oct2017() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Monthly, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "01/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/11/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Feb2017() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 1] = 13
        val helper = BudgetTypeHelper(BudgetType.Monthly, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "01/02/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/03/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_3_30() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2016, 3] = 20
        val helper = BudgetTypeHelper(BudgetType.Monthly, 3, 30, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "03/04/2016", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/05/2016", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_29_3() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2016, 3] = 20
        val helper = BudgetTypeHelper(BudgetType.Monthly, 29, 3, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "29/04/2016", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "03/05/2016", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_15_10() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2016, 3] = 20
        val helper = BudgetTypeHelper(BudgetType.Monthly, 15, 10, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "15/04/2016", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "10/05/2016", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_2_11() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 2, 11, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "01/02/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/12/2017", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_1_12() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 1, 12, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "01/01/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/01/2018", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_9_5() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 9, 5, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "01/09/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/06/2018", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_10_5() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 10, 5, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "01/10/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/06/2018", sdf.format(helper.dateEnd))
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_11_5() {
        val calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 11, 5, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date", "01/11/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date", "01/06/2018", sdf.format(helper.dateEnd))
    }

    @Test
    fun dateWeekly() {
        var calendar = Calendar.getInstance(mLocale!!)
        calendar[2015, 6] = 31
        var helper = BudgetTypeHelper(BudgetType.Weekly, 1, 7, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assert.assertEquals("Wrong start date 31.07.2015, 1-7", "27/07/2015", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date 31.07.2015, 1-7", "03/08/2015", sdf.format(helper.dateEnd))
        helper = BudgetTypeHelper(BudgetType.Weekly, 2, 6, calendar.time, mLocale)
        Assert.assertEquals("Wrong start date 31.07.2015, 2-6", "28/07/2015", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date 31.07.2015, 2-6", "02/08/2015", sdf.format(helper.dateEnd))
        helper = BudgetTypeHelper(BudgetType.Weekly, -10, 17, calendar.time, mLocale)
        Assert.assertEquals("Wrong start date 31.07.2015, (-10)-17", "27/07/2015", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date 31.07.2015, (-10)-17", "03/08/2015", sdf.format(helper.dateEnd))
        helper = BudgetTypeHelper(BudgetType.Weekly, 1, 17, calendar.time, mLocale)
        Assert.assertEquals("Wrong start date 31.07.2015, 1-17", "27/07/2015", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date 31.07.2015, 1-17", "03/08/2015", sdf.format(helper.dateEnd))
        calendar = Calendar.getInstance(mLocale!!)
        calendar[2017, 3] = 9
        helper = BudgetTypeHelper(BudgetType.Weekly, 1, 6, calendar.time, mLocale)
        Assert.assertEquals("Wrong start date 09.04.2017, 0-6", "03/04/2017", sdf.format(helper.dateStart))
        Assert.assertEquals("Wrong end date 09.04.2017, 0-6", "09/04/2017", sdf.format(helper.dateEnd))
    }
}