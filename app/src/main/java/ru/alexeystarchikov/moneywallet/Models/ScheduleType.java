package ru.alexeystarchikov.moneywallet.Models;

public enum ScheduleType {

    None,
    Once,
    EveryDay,
    EveryNDays,
    EveryWeek,
    EveryNWeeks,
    EveryMonth,
    LastDayOfEveryMonth,
    EveryNMonths,
    EveryYear,
    EveryDaysOfWeek,
    EverySomeDayOfWeekOfMonth,
    EveryFirstBankingDayOfMonth,
    EveryLastBankingDayOfMonth;

    public int getInt() {
        return ordinal();
    }

    public static ScheduleType fromInt(int  value) {
        return ScheduleType.values()[value];
    }

}
