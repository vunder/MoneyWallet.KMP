package ru.alexeystarchikov.moneywallet.models

enum class ReviewType {
    DayIncome, DayExpense, WeekIncome, WeekExpense, MonthIncome, MonthExpense, Total;

    val isDay: Boolean
        get() = this == DayIncome || this == DayExpense

    val isWeek: Boolean
        get() = this == WeekIncome || this == WeekExpense

    val isMonth: Boolean
        get() = this == MonthIncome || this == MonthExpense

    val isIncome: Boolean
        get() = this == DayIncome || this == WeekIncome || this == MonthIncome

    val isExpense: Boolean
        get() = this == DayExpense || this == WeekExpense || this == MonthExpense
}