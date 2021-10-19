package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*
import ru.alexeystarchikov.moneywallet.models.BudgetType
import java.text.SimpleDateFormat
import java.util.*

class BudgetTypeHelperUnitTest {
    private lateinit var mLocale: Locale

    @BeforeEach
    fun setup() {
        mLocale = Locale("ru", "ru")
    }

    @Test
    fun rangeWeeklyBudget() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2018, 2] = 11
        val helper = BudgetTypeHelper(BudgetType.Weekly, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("05/03/2018", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("12/03/2018", sdf.format(helper.dateEnd), "Wrong end date")
        Assertions.assertEquals(
            "11/03/2018",
            sdf.format(helper.budgetDateEnd),
            "Wrong budget end date"
        )
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_1_6() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 1, 6, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("09/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("15/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_1_4() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 1, 4, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("09/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("13/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_4_1() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 4, 1, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("12/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("17/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_3_1() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("11/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("17/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_09Oct2017_3_1() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 9
        val helper = BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("04/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("10/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_09Oct2017_5_3() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 9
        val helper = BudgetTypeHelper(BudgetType.Weekly, 5, 3, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("06/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("12/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Oct2017() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 13
        val helper = BudgetTypeHelper(BudgetType.Monthly, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/11/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Feb2017() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 1] = 13
        val helper = BudgetTypeHelper(BudgetType.Monthly, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/02/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/03/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_3_30() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2016, 3] = 20
        val helper = BudgetTypeHelper(BudgetType.Monthly, 3, 30, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("03/04/2016", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/05/2016", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_29_3() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2016, 3] = 20
        val helper = BudgetTypeHelper(BudgetType.Monthly, 29, 3, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("29/04/2016", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("03/05/2016", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_15_10() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2016, 3] = 20
        val helper = BudgetTypeHelper(BudgetType.Monthly, 15, 10, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("15/04/2016", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("10/05/2016", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_2_11() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 2, 11, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/02/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/12/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_1_12() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 1, 12, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/01/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/01/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_9_5() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 9, 5, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/09/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/06/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_10_5() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 10, 5, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/06/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_11_5() {
        val calendar = Calendar.getInstance(mLocale)
        calendar[2017, 9] = 14
        val helper = BudgetTypeHelper(BudgetType.Yearly, 11, 5, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals("01/11/2017", sdf.format(helper.dateStart), "Wrong start date")
        Assertions.assertEquals("01/06/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    fun dateWeekly() {
        var calendar = Calendar.getInstance(mLocale)
        calendar[2015, 6] = 31
        var helper = BudgetTypeHelper(BudgetType.Weekly, 1, 7, calendar.time, mLocale)
        val sdf = SimpleDateFormat("dd/MM/yyyy")
        Assertions.assertEquals(
            "27/07/2015",
            sdf.format(helper.dateStart),
            "Wrong start date 31.07.2015, 1-7"
        )
        Assertions.assertEquals(
            "03/08/2015",
            sdf.format(helper.dateEnd),
            "Wrong end date 31.07.2015, 1-7"
        )
        helper = BudgetTypeHelper(BudgetType.Weekly, 2, 6, calendar.time, mLocale)
        Assertions.assertEquals(
            "28/07/2015",
            sdf.format(helper.dateStart),
            "Wrong start date 31.07.2015, 2-6"
        )
        Assertions.assertEquals(
            "02/08/2015",
            sdf.format(helper.dateEnd),
            "Wrong end date 31.07.2015, 2-6"
        )
        helper = BudgetTypeHelper(BudgetType.Weekly, -10, 17, calendar.time, mLocale)
        Assertions.assertEquals(
            "27/07/2015",
            sdf.format(helper.dateStart),
            "Wrong start date 31.07.2015, (-10)-17"
        )
        Assertions.assertEquals(
            "03/08/2015",
            sdf.format(helper.dateEnd),
            "Wrong end date 31.07.2015, (-10)-17"
        )
        helper = BudgetTypeHelper(BudgetType.Weekly, 1, 17, calendar.time, mLocale)
        Assertions.assertEquals(
            "27/07/2015",
            sdf.format(helper.dateStart),
            "Wrong start date 31.07.2015, 1-17"
        )
        Assertions.assertEquals(
            "03/08/2015",
            sdf.format(helper.dateEnd),
            "Wrong end date 31.07.2015, 1-17"
        )
        calendar = Calendar.getInstance(mLocale)
        calendar[2017, 3] = 9
        helper = BudgetTypeHelper(BudgetType.Weekly, 1, 6, calendar.time, mLocale)
        Assertions.assertEquals(
            "03/04/2017",
            sdf.format(helper.dateStart),
            "Wrong start date 09.04.2017, 0-6"
        )
        Assertions.assertEquals(
            "09/04/2017",
            sdf.format(helper.dateEnd),
            "Wrong end date 09.04.2017, 0-6"
        )
    }
}
