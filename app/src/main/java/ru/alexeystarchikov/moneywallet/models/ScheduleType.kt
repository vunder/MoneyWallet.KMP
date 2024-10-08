package ru.alexeystarchikov.moneywallet.models

enum class ScheduleType(private val internalValue: Int) {
    AccountInterest(-1),
    None(0),
    Once(1),
    EveryDay(2),
    EveryNDays(3),
    EveryWeek(4),
    EveryNWeeks(5),
    EveryMonth(6),
    LastDayOfEveryMonth(7),
    EveryNMonths(8),
    EveryYear(9),
    EveryDaysOfWeek(10),
    EverySomeDayOfWeekOfMonth(11),
    EveryFirstBankingDayOfMonth(12),
    EveryLastBankingDayOfMonth(13);

    fun getInt(): Int = internalValue

    fun hasPeriod() = this == EveryNDays || this == EveryNWeeks || this == EveryNMonths

    fun isRepeatable() = this != Once

    companion object {
        private val values_map = entries.associateBy { it.internalValue }

        fun fromInt(value: Int): ScheduleType = values_map[value] ?: entries.first { it.internalValue == value }
    }
}