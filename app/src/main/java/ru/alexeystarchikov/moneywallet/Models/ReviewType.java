package ru.alexeystarchikov.moneywallet.Models;

public enum ReviewType {

    DayIncome,
    DayExpense,
    WeekIncome,
    WeekExpense,
    MonthIncome,
    MonthExpense,
    Total;

    public boolean isDay() {
        return this == DayIncome || this == DayExpense;
    }

    public boolean isWeek() {
        return this == WeekIncome || this == WeekExpense;
    }

    public boolean isMonth() {
        return this == MonthIncome || this == MonthExpense;
    }

    public boolean isIncome() {
        return this == DayIncome || this == WeekIncome || this == MonthIncome;
    }

    public boolean isExpense() {
        return this == DayExpense || this == WeekExpense || this == MonthExpense;
    }

}
