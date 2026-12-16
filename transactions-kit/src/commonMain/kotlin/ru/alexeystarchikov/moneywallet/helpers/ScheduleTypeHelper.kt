package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.models.ScheduleType

fun ScheduleType.getNextPayDate(
    startDate: LocalDateTime,
    lastDate: LocalDateTime,
    payedCount: Int,
    repeatPeriod: Int?,
    businessDaysOnly: Boolean,
    locale: String,
    now: LocalDateTime = currentLocalDateTime()
): LocalDateTime {
    var nextPayDate = lastDate
    val dateForMaxDate = now.let {
        if (it > lastDate)
            it
        else
            lastDate
    }
    var maxPeriodDate = dateForMaxDate.let {
        LocalDate(it.year, it.month, it.date.daysInMonth()).atTime(it.time)
    }
    var startCalendar = startDate
    if (this === ScheduleType.EveryDay) {
        if (payedCount > 0)
            nextPayDate = nextPayDate.date.plus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)
        maxPeriodDate = maxPeriodDate.date.plus(1, DateTimeUnit.MONTH).atTime(maxPeriodDate.time)
    } else if (this === ScheduleType.EveryNDays) {
        if (payedCount > 0)
            nextPayDate =
                nextPayDate.date.plus(repeatPeriod ?: 1, DateTimeUnit.DAY).atTime(nextPayDate.time)
    } else if (this === ScheduleType.EveryWeek) {
        startCalendar =
            startCalendar.date.plus(payedCount, DateTimeUnit.WEEK).atTime(startCalendar.time)
        nextPayDate = startCalendar
        maxPeriodDate = nextPayDate
        maxPeriodDate = maxPeriodDate.date
            .plus(
                7 - nextPayDate.dayOfWeek.isoDayNumber + currentPlatform.getFirstDayOfWeek(locale),
                DateTimeUnit.DAY
            )
            .atTime(maxPeriodDate.time)
    } else if (this === ScheduleType.EveryNWeeks) {
        startCalendar = startCalendar.date
            .plus((repeatPeriod ?: 1) * payedCount, DateTimeUnit.WEEK)
            .atTime(startCalendar.time)
        nextPayDate = startCalendar
        maxPeriodDate = nextPayDate
        maxPeriodDate = maxPeriodDate.date
            .plus(
                7 - nextPayDate.dayOfWeek.isoDayNumber + currentPlatform.getFirstDayOfWeek(locale),
                DateTimeUnit.DAY
            )
            .atTime(maxPeriodDate.time)
    } else if (this === ScheduleType.EveryMonth || this == ScheduleType.AccountInterest) {
        startCalendar = startCalendar.date
            .plus(payedCount, DateTimeUnit.MONTH)
            .atTime(startCalendar.time)
        nextPayDate = startCalendar
        maxPeriodDate = nextPayDate
        maxPeriodDate = LocalDate(
            maxPeriodDate.year,
            maxPeriodDate.month,
            maxPeriodDate.daysInMonth()
        ).atTime(maxPeriodDate.time)
    } else if (this === ScheduleType.EveryNMonths) {
        startCalendar =
            startCalendar.date.plus((repeatPeriod ?: 1) * payedCount, DateTimeUnit.MONTH)
                .atTime(startCalendar.time)
        nextPayDate = startCalendar
        maxPeriodDate = nextPayDate
        maxPeriodDate = LocalDate(
            maxPeriodDate.year,
            maxPeriodDate.month,
            maxPeriodDate.daysInMonth()
        ).atTime(maxPeriodDate.time)
    } else if (this === ScheduleType.LastDayOfEveryMonth) {
        //Getting month of next payment
        if (payedCount > 0)
            nextPayDate = nextPayDate.date.plus(1, DateTimeUnit.MONTH).atTime(nextPayDate.time)
        nextPayDate =
            LocalDate(nextPayDate.year, nextPayDate.month, nextPayDate.daysInMonth()).atTime(
                nextPayDate.time
            )
        maxPeriodDate = nextPayDate
    } else if (this === ScheduleType.EveryYear) {
        startCalendar =
            startCalendar.date.plus(payedCount, DateTimeUnit.YEAR).atTime(startCalendar.time)
        nextPayDate = startCalendar
        maxPeriodDate = nextPayDate
        maxPeriodDate = LocalDate(
            maxPeriodDate.year,
            maxPeriodDate.month,
            maxPeriodDate.daysInMonth()
        ).atTime(maxPeriodDate.time)
    } else if (this === ScheduleType.EveryDaysOfWeek) {
        if (payedCount > 0)
            nextPayDate = nextPayDate.date.plus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)
        if (repeatPeriod != null) {
            // Increasing until reach next available day
            while (true) {
                // Align day of week number with C# (Sunday=0, Monday=1, Tuesday=2, etc.)
                val dow = when (val x = nextPayDate.dayOfWeek.isoDayNumber) {
                    7 -> 0
                    else -> x
                }
                val shift = 1 shl dow
                if (repeatPeriod and shift == 0) {
                    nextPayDate =
                        nextPayDate.date.plus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)
                } else {
                    break
                }
            }
        }
        //TODO: Add maxPeriodDate or override workingDaysOnly calculation
    } else if (this === ScheduleType.EverySomeDayOfWeekOfMonth) {
        if (payedCount > 0)
            nextPayDate = nextPayDate.date.plus(1, DateTimeUnit.MONTH).atTime(nextPayDate.time)
        nextPayDate = LocalDate(nextPayDate.year, nextPayDate.month, 1)
            .atTime(startCalendar.time)
        if (repeatPeriod != null) {
            // Converting day of week to IsoDayNumber
            val dayOfWeek = when (val dow = repeatPeriod and 0xff) {
                0 -> 7 // Sunday
                else -> dow
            }
            when (val weekNumber = repeatPeriod shr 8 and 0xff) {
                0 -> while (nextPayDate.dayOfWeek.isoDayNumber != dayOfWeek)
                    nextPayDate =
                        nextPayDate.date.plus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)

                1, 2, 3 -> {
                    //Shifting to the next week
                    var weeksShift = weekNumber
                    if (nextPayDate.dayOfWeek.isoDayNumber != currentPlatform.getFirstDayOfWeek(
                            locale
                        ) || dayOfWeek > nextPayDate.dayOfWeek.isoDayNumber
                    ) {
                        if (nextPayDate.dayOfWeek.isoDayNumber != currentPlatform.getFirstDayOfWeek(
                                locale
                            )
                        ) {
                            --weeksShift
                            nextPayDate = nextPayDate.date
                                .plus(
                                    (7 - (nextPayDate.dayOfWeek.isoDayNumber - currentPlatform.getFirstDayOfWeek(
                                        locale
                                    ))) % 7,
                                    DateTimeUnit.DAY
                                )
                                .atTime(nextPayDate.time)
                        }
                    }
                    nextPayDate = nextPayDate.date.plus(weeksShift, DateTimeUnit.WEEK)
                        .atTime(nextPayDate.time)
                    while (nextPayDate.dayOfWeek.isoDayNumber != dayOfWeek)
                        nextPayDate =
                            nextPayDate.date.plus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)
                }

                else -> {
                    nextPayDate = LocalDate(
                        nextPayDate.year,
                        nextPayDate.month,
                        nextPayDate.daysInMonth()
                    ).atTime(nextPayDate.time)
                    while (nextPayDate.dayOfWeek.isoDayNumber != dayOfWeek)
                        nextPayDate =
                            nextPayDate.date.minus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)
                }
            }
        }
    } else if (this === ScheduleType.EveryFirstBankingDayOfMonth) {
        if (payedCount > 0)
            nextPayDate = nextPayDate.date.plus(1, DateTimeUnit.MONTH).atTime(nextPayDate.time)
        nextPayDate =
            LocalDate(nextPayDate.year, nextPayDate.month, 1).atTime(startCalendar.time)
        while (nextPayDate.dayOfWeek == DayOfWeek.SATURDAY || nextPayDate.dayOfWeek == DayOfWeek.SUNDAY)
            nextPayDate = nextPayDate.date.plus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)
    } else if (this === ScheduleType.EveryLastBankingDayOfMonth) {
        if (payedCount > 0)
            nextPayDate = nextPayDate.date.plus(1, DateTimeUnit.MONTH).atTime(nextPayDate.time)
        nextPayDate =
            LocalDate(nextPayDate.year, nextPayDate.month, nextPayDate.daysInMonth()).atTime(
                startCalendar.time
            )
        maxPeriodDate = nextPayDate
        while (nextPayDate.dayOfWeek == DayOfWeek.SATURDAY || nextPayDate.dayOfWeek == DayOfWeek.SUNDAY)
            nextPayDate = nextPayDate.date.minus(1, DateTimeUnit.DAY).atTime(nextPayDate.time)
    }
    if (businessDaysOnly) {
        var date = nextPayDate
        while (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY)
            date = date.date.plus(1, DateTimeUnit.DAY).atTime(date.time)
        if (date > maxPeriodDate) {
            date = nextPayDate
            while (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY)
                date = date.date.minus(1, DateTimeUnit.DAY).atTime(date.time)
            if (date < lastDate) {
                date = nextPayDate
            }
        }
        nextPayDate = date
    }

    return nextPayDate
}

fun ScheduleType.getNextPayDate(
    startDate: LocalDateTime,
    lastDate: LocalDateTime,
    payedCount: Int,
    repeatPeriod: Int?,
    businessDaysOnly: Boolean
): LocalDateTime {
    return this.getNextPayDate(
        startDate,
        lastDate,
        payedCount,
        repeatPeriod,
        businessDaysOnly,
        ""
    )
}
