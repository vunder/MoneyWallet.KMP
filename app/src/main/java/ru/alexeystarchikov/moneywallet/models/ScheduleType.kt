package ru.alexeystarchikov.moneywallet.models

enum class ScheduleType {
    None, Once, EveryDay, EveryNDays, EveryWeek, EveryNWeeks, EveryMonth, LastDayOfEveryMonth, EveryNMonths, EveryYear, EveryDaysOfWeek, EverySomeDayOfWeekOfMonth, EveryFirstBankingDayOfMonth, EveryLastBankingDayOfMonth;

    fun getInt(): Int = ordinal

    fun hasPeriod() = this == EveryNDays || this == EveryNWeeks || this == EveryNMonths

    fun isRepeatable() = this != Once

    companion object {
        fun fromInt(value: Int): ScheduleType = entries[value]
    }
}