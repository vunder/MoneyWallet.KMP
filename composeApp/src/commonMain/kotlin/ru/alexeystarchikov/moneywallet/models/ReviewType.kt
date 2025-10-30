package ru.alexeystarchikov.moneywallet.models

enum class ReviewType {
    DayIncome, DayExpense, WeekIncome, WeekExpense, MonthIncome, MonthExpense, YearIncome, YearExpense, Total;

    val isDay: Boolean
        get() = this == DayIncome || this == DayExpense

    val isWeek: Boolean
        get() = this == WeekIncome || this == WeekExpense

    val isMonth: Boolean
        get() = this == MonthIncome || this == MonthExpense

    val isYear: Boolean
        get() = this == YearIncome || this == YearExpense

    val isIncome: Boolean
        get() = this == DayIncome || this == WeekIncome || this == MonthIncome || this == YearIncome

    val isExpense: Boolean
        get() = this == DayExpense || this == WeekExpense || this == MonthExpense || this == YearExpense
}