package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 03.09.2017.
 */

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

}
