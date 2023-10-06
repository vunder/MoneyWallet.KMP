package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ReviewTypeUnitTest {
    @ParameterizedTest(name = "Should be income review type")
    @EnumSource(
        value = ReviewType::class,
        names = ["DayIncome", "WeekIncome", "MonthIncome", "YearIncome"]
    )
    fun shouldBeIncomeType(type: ReviewType) {
        Assertions.assertTrue(type.isIncome)
    }

    @ParameterizedTest(name = "Should be expense review type")
    @EnumSource(
        value = ReviewType::class,
        names = ["DayExpense", "WeekExpense", "MonthExpense", "YearExpense"]
    )
    fun shouldBeExpenseType(type: ReviewType) {
        Assertions.assertTrue(type.isExpense)
    }

    @ParameterizedTest(name = "Should be daily type")
    @EnumSource(value = ReviewType::class, names = ["DayIncome", "DayExpense"])
    fun shouldBeDay(type: ReviewType) {
        Assertions.assertTrue(type.isDay)
    }

    @ParameterizedTest(name = "Should be weekly type")
    @EnumSource(value = ReviewType::class, names = ["WeekIncome", "WeekExpense"])
    fun shouldBeWeek(type: ReviewType) {
        Assertions.assertTrue(type.isWeek)
    }

    @ParameterizedTest(name = "Should be monthly type")
    @EnumSource(value = ReviewType::class, names = ["MonthIncome", "MonthExpense"])
    fun shouldBeMonth(type: ReviewType) {
        Assertions.assertTrue(type.isMonth)
    }

    @ParameterizedTest(name = "Should be yearly type")
    @EnumSource(value = ReviewType::class, names = ["YearIncome", "YearExpense"])
    fun shouldBeYear(type: ReviewType) {
        Assertions.assertTrue(type.isYear)
    }
}