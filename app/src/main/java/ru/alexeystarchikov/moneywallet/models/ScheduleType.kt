package ru.alexeystarchikov.moneywallet.models

enum class ScheduleType {
    None, Once, EveryDay, EveryNDays, EveryWeek, EveryNWeeks, EveryMonth, LastDayOfEveryMonth, EveryNMonths, EveryYear, EveryDaysOfWeek, EverySomeDayOfWeekOfMonth, EveryFirstBankingDayOfMonth, EveryLastBankingDayOfMonth;

    fun getInt(): Int {
        return ordinal
    }

    companion object {
        fun fromInt(value: Int): ScheduleType {
            return values()[value]
        }
    }
}