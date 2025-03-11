package ru.alexeystarchikov.moneywallet.models

import kotlin.test.Test
import kotlin.test.assertTrue

class ReviewTypeUnitTest {
    @Test
    fun `Should be income review type`() {
        listOf(
            ReviewType.DayIncome,
            ReviewType.WeekIncome,
            ReviewType.MonthIncome,
            ReviewType.YearIncome
        )
            .forEach { assertTrue(it.isIncome) }
    }

    @Test
    fun `Should be expense review type`() {
        listOf(
            ReviewType.DayExpense,
            ReviewType.WeekExpense,
            ReviewType.MonthExpense,
            ReviewType.YearExpense
        ).forEach {
            assertTrue(it.isExpense)
        }
    }

    @Test
    fun `Should be daily type`() {
        listOf(ReviewType.DayIncome, ReviewType.DayExpense).forEach {
            assertTrue(it.isDay)
        }
    }

    @Test
    fun `Should be weekly type`() {
        listOf(ReviewType.WeekIncome, ReviewType.WeekExpense).forEach {
            assertTrue(it.isWeek)
        }
    }

    @Test
    fun `Should be monthly type`() {
        listOf(ReviewType.MonthIncome, ReviewType.MonthExpense).forEach {
            assertTrue(it.isMonth)
        }
    }

    @Test
    fun `Should be yearly type`() {
        listOf(ReviewType.YearIncome, ReviewType.YearExpense).forEach {
            assertTrue(it.isYear)
        }
    }
}