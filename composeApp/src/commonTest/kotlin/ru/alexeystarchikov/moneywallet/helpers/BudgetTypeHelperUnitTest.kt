package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BudgetTypeHelperUnitTest {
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
        val helper = BudgetTypeHelper(BudgetType.Weekly, LocalDateTime(2018, 3, 11, 0, 0), mLocale)
        assertEquals("05/03/2018", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("12/03/2018", sdf.format(helper.dateEnd), "Wrong end date")
        assertEquals(
            "11/03/2018",
            sdf.format(helper.budgetDateEnd),
            "Wrong budget end date"
        )
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_1_6() {
        val helper =
            BudgetTypeHelper(BudgetType.Weekly, 1, 6, LocalDateTime(2017, 10, 13, 0, 0), mLocale)
        assertEquals("09/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("15/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_1_4() {
        val helper =
            BudgetTypeHelper(BudgetType.Weekly, 1, 4, LocalDateTime(2017, 10, 13, 0, 0), mLocale)
        assertEquals("09/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("13/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_4_1() {
        val helper =
            BudgetTypeHelper(BudgetType.Weekly, 4, 1, LocalDateTime(2017, 10, 13, 0, 0), mLocale)
        assertEquals("12/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("17/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_13Oct2017_3_1() {
        val helper =
            BudgetTypeHelper(BudgetType.Weekly, 3, 1, LocalDateTime(2017, 10, 13, 0, 0), mLocale)
        assertEquals("11/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("17/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_09Oct2017_3_1() {
        val helper =
            BudgetTypeHelper(BudgetType.Weekly, 3, 1, LocalDateTime(2017, 10, 9, 0, 0), mLocale)
        assertEquals("04/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("10/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateWeeklyRangeForDate_09Oct2017_5_3() {
        val helper =
            BudgetTypeHelper(BudgetType.Weekly, 5, 3, LocalDateTime(2017, 10, 9, 0, 0), mLocale)
        assertEquals("06/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("12/10/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    fun `Sunday-first weekly budget should start on Sunday for every day of the week`() {
        (20..26).forEach { day ->
            val helper =
                BudgetTypeHelper(BudgetType.Weekly, LocalDateTime(2026, 12, day, 15, 30), "en-us")
            assertEquals(LocalDateTime(2026, 12, 20, 0, 0), helper.dateStart, "Start on $day")
            assertEquals(LocalDateTime(2026, 12, 27, 0, 0), helper.dateEnd, "End on $day")
        }
    }

    @Test
    fun `Sunday-first weekly budget crossing the week boundary`() {
        // Friday-Monday
        (20..24).forEach { day ->
            val helper = BudgetTypeHelper(
                BudgetType.Weekly, 5, 1, LocalDateTime(2026, 12, day, 0, 0), "en-us"
            )
            val (start, end) = 18 to 22
            assertEquals(LocalDateTime(2026, 12, start, 0, 0), helper.dateStart, "Start on $day")
            assertEquals(LocalDateTime(2026, 12, end, 0, 0), helper.dateEnd, "End on $day")
        }
    }

    @Test
    fun `Weekly budget days should not depend on locale`() {
        listOf("ru-ru", "en-us").forEach { locale ->
            // 21-25 December 2026 are Monday-Friday
            (21..27).forEach { day ->
                val helper = BudgetTypeHelper(
                    BudgetType.Weekly, 1, 5, LocalDateTime(2026, 12, day, 0, 0), locale
                )
                assertEquals(LocalDateTime(2026, 12, 21, 0, 0), helper.dateStart, "$locale start on $day")
                assertEquals(LocalDateTime(2026, 12, 26, 0, 0), helper.dateEnd, "$locale end on $day")
            }
        }
    }

    @Test
    fun `Weekly budget should show the last started period until the next one starts`() {
        // Wednesday-Friday, 23 December 2026 is Wednesday
        mapOf(21 to 16, 22 to 16, 23 to 23, 25 to 23, 26 to 23, 27 to 23).forEach { (day, start) ->
            val helper = BudgetTypeHelper(
                BudgetType.Weekly, 3, 5, LocalDateTime(2026, 12, day, 0, 0), mLocale
            )
            assertEquals(LocalDateTime(2026, 12, start, 0, 0), helper.dateStart, "Start on $day")
            assertEquals(LocalDateTime(2026, 12, start + 3, 0, 0), helper.dateEnd, "End on $day")
        }
    }

    @Test
    fun `Weekly budget starting and ending on the same day should last one day`() {
        (0..6).forEach { weekday ->
            // 20 December 2026 is Sunday
            val helper = BudgetTypeHelper(
                BudgetType.Weekly, weekday, weekday, LocalDateTime(2026, 12, 26, 0, 0), mLocale
            )
            assertEquals(LocalDateTime(2026, 12, 20 + weekday, 0, 0), helper.dateStart)
            assertEquals(LocalDateTime(2026, 12, 21 + weekday, 0, 0), helper.dateEnd)
        }
    }

    @Test
    fun `Weekly budget should read both 0 and legacy 7 as Sunday`() {
        listOf(0, 7).forEach { sunday ->
            val helper = BudgetTypeHelper(
                BudgetType.Weekly, 1, sunday, LocalDateTime(2026, 12, 23, 0, 0), "en-us"
            )
            assertEquals(LocalDateTime(2026, 12, 21, 0, 0), helper.dateStart)
            assertEquals(LocalDateTime(2026, 12, 28, 0, 0), helper.dateEnd)
        }
    }

    @Test
    fun `Monday-first weekly budget crossing the week boundary`() {
        // Friday-Wednesday; 9-11 October 2017 are Monday-Wednesday
        (9..11).forEach { day ->
            val helper = BudgetTypeHelper(
                BudgetType.Weekly, 5, 3, LocalDateTime(2017, 10, day, 0, 0), mLocale
            )
            assertEquals(LocalDateTime(2017, 10, 6, 0, 0), helper.dateStart, "Start on $day")
            assertEquals(LocalDateTime(2017, 10, 12, 0, 0), helper.dateEnd, "End on $day")
        }
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Oct2017() {
        val helper =
            BudgetTypeHelper(BudgetType.Monthly, LocalDateTime(2017, 10, 13, 0, 0), mLocale)
        assertEquals("01/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/11/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Feb2017() {
        val helper = BudgetTypeHelper(BudgetType.Monthly, LocalDateTime(2017, 2, 13, 0, 0), mLocale)
        assertEquals("01/02/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/03/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_3_30() {
        val helper =
            BudgetTypeHelper(BudgetType.Monthly, 3, 30, LocalDateTime(2016, 4, 20, 0, 0), mLocale)
        assertEquals("03/04/2016", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/05/2016", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_29_3() {
        val helper =
            BudgetTypeHelper(BudgetType.Monthly, 29, 3, LocalDateTime(2016, 4, 20, 0, 0), mLocale)
        assertEquals("29/04/2016", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("03/05/2016", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateMonthlyRangeForDate_Apr2016_15_10() {
        val helper =
            BudgetTypeHelper(BudgetType.Monthly, 15, 10, LocalDateTime(2016, 4, 20, 0, 0), mLocale)
        assertEquals("15/04/2016", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("10/05/2016", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_2_11() {
        val helper =
            BudgetTypeHelper(BudgetType.Yearly, 2, 11, LocalDateTime(2017, 10, 14, 0, 0), mLocale)
        assertEquals("01/02/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/12/2017", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_1_12() {
        val helper =
            BudgetTypeHelper(BudgetType.Yearly, 1, 12, LocalDateTime(2017, 10, 14, 0, 0), mLocale)
        assertEquals("01/01/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/01/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_9_5() {
        val helper =
            BudgetTypeHelper(BudgetType.Yearly, 9, 5, LocalDateTime(2017, 10, 14, 0, 0), mLocale)
        assertEquals("01/09/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/06/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_10_5() {
        val helper =
            BudgetTypeHelper(BudgetType.Yearly, 10, 5, LocalDateTime(2017, 10, 14, 0, 0), mLocale)
        assertEquals("01/10/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/06/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    @Throws(Exception::class)
    fun dateYearlyRangeForDate_14Oct2017_11_5() {
        val helper =
            BudgetTypeHelper(BudgetType.Yearly, 11, 5, LocalDateTime(2017, 10, 14, 0, 0), mLocale)
        assertEquals("01/11/2017", sdf.format(helper.dateStart), "Wrong start date")
        assertEquals("01/06/2018", sdf.format(helper.dateEnd), "Wrong end date")
    }

    @Test
    fun `Yearly budget crossing New Year should start last year until its end month is over`() {
        // April-March
        val expectedStartYears = mapOf(2 to 2025, 3 to 2025, 4 to 2026, 12 to 2026)
        expectedStartYears.forEach { (month, startYear) ->
            val helper = BudgetTypeHelper(
                BudgetType.Yearly, 4, 3, LocalDateTime(2026, month, 10, 0, 0), mLocale
            )
            assertEquals(
                LocalDateTime(startYear, 4, 1, 0, 0), helper.dateStart, "Start in month $month"
            )
            assertEquals(
                LocalDateTime(startYear + 1, 4, 1, 0, 0), helper.dateEnd, "End in month $month"
            )
        }
    }

    @Test
    fun `Yearly budget starting and ending in the same month should last one month`() {
        (3..5).forEach { month ->
            val helper = BudgetTypeHelper(
                BudgetType.Yearly, 4, 4, LocalDateTime(2026, month, 10, 0, 0), mLocale
            )
            assertEquals(LocalDateTime(2026, 4, 1, 0, 0), helper.dateStart, "Start in month $month")
            assertEquals(LocalDateTime(2026, 5, 1, 0, 0), helper.dateEnd, "End in month $month")
        }
    }

    @Test
    fun dateWeekly() {
        val date = LocalDateTime(2015, 7, 31, 0, 0)
        var helper = BudgetTypeHelper(BudgetType.Weekly, 1, 7, date, mLocale)
        assertEquals(
            "27/07/2015",
            sdf.format(helper.dateStart),
            "Wrong start date 31.07.2015, 1-7"
        )
        assertEquals(
            "03/08/2015",
            sdf.format(helper.dateEnd),
            "Wrong end date 31.07.2015, 1-7"
        )
        helper = BudgetTypeHelper(BudgetType.Weekly, 2, 6, date, mLocale)
        assertEquals(
            "28/07/2015",
            sdf.format(helper.dateStart),
            "Wrong start date 31.07.2015, 2-6"
        )
        assertEquals(
            "02/08/2015",
            sdf.format(helper.dateEnd),
            "Wrong end date 31.07.2015, 2-6"
        )
        helper = BudgetTypeHelper(BudgetType.Weekly, 1, 17, date, mLocale)
        assertEquals(
            "27/07/2015",
            sdf.format(helper.dateStart),
            "Wrong start date 31.07.2015, 1-17"
        )
        assertEquals(
            "03/08/2015",
            sdf.format(helper.dateEnd),
            "Wrong end date 31.07.2015, 1-17"
        )
        helper = BudgetTypeHelper(BudgetType.Weekly, 1, 6, LocalDateTime(2017, 4, 9, 0, 0), mLocale)
        assertEquals(
            "03/04/2017",
            sdf.format(helper.dateStart),
            "Wrong start date 09.04.2017, 0-6"
        )
        assertEquals(
            "09/04/2017",
            sdf.format(helper.dateEnd),
            "Wrong end date 09.04.2017, 0-6"
        )
    }

    @Test
    fun `should consider max days in month for monthly budget`() {
        val helper =
            BudgetTypeHelper(BudgetType.Monthly, 31, 31, LocalDateTime(2025, 9, 30, 0, 0), mLocale)
        assertEquals("2025-09-30", helper.dateStart.date.toString(), "Wrong start date")
        assertEquals("2025-09-30", helper.dateEnd.date.toString(), "Wrong end date")
    }

    @Test
    fun oneTimeBudgetShouldUseItsOwnPeriodForAnyDate() {
        val budget = Budget(
            type = BudgetType.OneTime,
            periodStart = LocalDateTime(2026, 5, 10, 0, 0),
            periodEnd = LocalDateTime(2026, 5, 21, 0, 0)
        )

        val helper = BudgetTypeHelper(budget, LocalDateTime(2027, 1, 1, 0, 0))

        assertEquals(LocalDateTime(2026, 5, 10, 0, 0), helper.dateStart)
        assertEquals(LocalDateTime(2026, 5, 21, 0, 0), helper.dateEnd)
        assertEquals(LocalDateTime(2026, 5, 20, 0, 0), helper.budgetDateEnd)
    }

    @Test
    fun recurringBudgetShouldUsePeriodContainingDate() {
        val budget = Budget(type = BudgetType.Monthly, startDate = 1, endDate = 31)

        val helper = BudgetTypeHelper(budget, LocalDateTime(2026, 4, 15, 0, 0))

        assertEquals(LocalDateTime(2026, 4, 1, 0, 0), helper.dateStart)
        assertEquals(LocalDateTime(2026, 5, 1, 0, 0), helper.dateEnd)
    }
}
