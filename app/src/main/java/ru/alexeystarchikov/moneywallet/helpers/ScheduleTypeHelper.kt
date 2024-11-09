package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.util.Calendar
import java.util.Locale

fun ScheduleType.getNextPayDate(
    startDate: LocalDateTime,
    lastDate: LocalDateTime,
    payedCount: Int,
    repeatPeriod: Int?,
    businessDaysOnly: Boolean,
    locale: Locale
): LocalDateTime {
    val nextPayDate = Calendar.getInstance(locale)
    nextPayDate.timeInMillis = lastDate.toInstant(TimeZone.currentSystemDefault())
        .toEpochMilliseconds()
    val maxPeriodDate = Calendar.getInstance(locale)
    maxPeriodDate[Calendar.DATE] = maxPeriodDate.getMaximum(Calendar.DATE)
    val startCalendar = Calendar.getInstance(locale)
    startCalendar.timeInMillis = startDate.toInstant(TimeZone.currentSystemDefault())
        .toEpochMilliseconds()
    if (this === ScheduleType.EveryDay) {
        if (payedCount > 0) nextPayDate.add(Calendar.DATE, 1)
    } else if (this === ScheduleType.EveryNDays) {
        if (payedCount > 0) nextPayDate.add(Calendar.DATE, repeatPeriod ?: 1)
    } else if (this === ScheduleType.EveryWeek) {
        startCalendar.add(Calendar.DATE, 7 * payedCount)
        nextPayDate.time = startCalendar.time
        maxPeriodDate.time = nextPayDate.time
        maxPeriodDate.add(
            Calendar.DATE,
            7 - nextPayDate[Calendar.DAY_OF_WEEK] + nextPayDate.firstDayOfWeek
        )
    } else if (this === ScheduleType.EveryNWeeks) {
        startCalendar.add(Calendar.DATE, 7 * (repeatPeriod ?: 1) * payedCount)
        nextPayDate.time = startCalendar.time
        maxPeriodDate.time = nextPayDate.time
        maxPeriodDate.add(
            Calendar.DATE,
            7 - nextPayDate[Calendar.DAY_OF_WEEK] + nextPayDate.firstDayOfWeek
        )
    } else if (this === ScheduleType.EveryMonth || this == ScheduleType.AccountInterest) {
        startCalendar.add(Calendar.MONTH, payedCount)
        nextPayDate.time = startCalendar.time
        maxPeriodDate.time = nextPayDate.time
        maxPeriodDate[Calendar.DAY_OF_MONTH] = maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH)
    } else if (this === ScheduleType.EveryNMonths) {
        startCalendar.add(Calendar.MONTH, (repeatPeriod ?: 1) * payedCount)
        nextPayDate.time = startCalendar.time
        maxPeriodDate.time = nextPayDate.time
        maxPeriodDate[Calendar.DAY_OF_MONTH] = maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH)
    } else if (this === ScheduleType.LastDayOfEveryMonth) {
        //Getting month of next payment
        if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
        nextPayDate[Calendar.DATE] = nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH)
        maxPeriodDate.time = nextPayDate.time
    } else if (this === ScheduleType.EveryYear) {
        startCalendar.add(Calendar.YEAR, payedCount)
        nextPayDate.time = startCalendar.time
        maxPeriodDate.time = nextPayDate.time
        maxPeriodDate[Calendar.DAY_OF_MONTH] = maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH)
    } else if (this === ScheduleType.EveryDaysOfWeek) {
        if (payedCount > 0) nextPayDate.add(Calendar.DATE, 1)
        if (repeatPeriod != null) {
            while (true) {
                val shift = 1 shl nextPayDate[Calendar.DAY_OF_WEEK] - 1
                if (repeatPeriod and shift == 0) {
                    nextPayDate.add(Calendar.DATE, 1)
                } else {
                    break
                }
            }
        }
        //TODO: Add maxPeriodDate or override workingDaysOnly calculation
    } else if (this === ScheduleType.EverySomeDayOfWeekOfMonth) {
        if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
        nextPayDate[Calendar.AM_PM] = startCalendar[Calendar.AM_PM]
        nextPayDate[Calendar.HOUR_OF_DAY] = startCalendar[Calendar.HOUR_OF_DAY]
        nextPayDate[Calendar.MINUTE] = startCalendar[Calendar.MINUTE]
        nextPayDate[Calendar.SECOND] = startCalendar[Calendar.SECOND]
        nextPayDate[Calendar.MILLISECOND] = startCalendar[Calendar.MILLISECOND]
        nextPayDate[Calendar.DAY_OF_MONTH] = 1
        if (repeatPeriod != null) {
            val dayOfWeek = repeatPeriod and 0xff
            when (val weekNumber = repeatPeriod shr 8 and 0xff) {
                0 -> while (nextPayDate[Calendar.DAY_OF_WEEK] - 1 != dayOfWeek) nextPayDate.add(
                    Calendar.DATE,
                    1
                )

                1, 2, 3 -> {
                    //Shifting to the next week
                    var weeksShift = weekNumber
                    if (nextPayDate[Calendar.DAY_OF_WEEK] != nextPayDate.firstDayOfWeek || dayOfWeek > nextPayDate[Calendar.DAY_OF_WEEK] - 1) {
                        if (nextPayDate[Calendar.DAY_OF_WEEK] != nextPayDate.firstDayOfWeek) {
                            --weeksShift
                            nextPayDate.add(
                                Calendar.DATE,
                                (7 - (nextPayDate[Calendar.DAY_OF_WEEK] - nextPayDate.firstDayOfWeek)) % 7
                            )
                        }
                    }
                    nextPayDate.add(Calendar.DATE, 7 * weeksShift)
                    while (nextPayDate[Calendar.DAY_OF_WEEK] - 1 != dayOfWeek) nextPayDate.add(
                        Calendar.DATE,
                        1
                    )
                }

                else -> {
                    nextPayDate[Calendar.DAY_OF_MONTH] =
                        nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH)
                    while (nextPayDate[Calendar.DAY_OF_WEEK] - 1 != dayOfWeek) nextPayDate.add(
                        Calendar.DATE,
                        -1
                    )
                }
            }
        }
    } else if (this === ScheduleType.EveryFirstBankingDayOfMonth) {
        if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
        nextPayDate[Calendar.AM_PM] = startCalendar[Calendar.AM_PM]
        nextPayDate[Calendar.HOUR_OF_DAY] = startCalendar[Calendar.HOUR_OF_DAY]
        nextPayDate[Calendar.MINUTE] = startCalendar[Calendar.MINUTE]
        nextPayDate[Calendar.SECOND] = startCalendar[Calendar.SECOND]
        nextPayDate[Calendar.MILLISECOND] = startCalendar[Calendar.MILLISECOND]
        nextPayDate[Calendar.DAY_OF_MONTH] = 1
        while (nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) nextPayDate.add(
            Calendar.DATE,
            1
        )
    } else if (this === ScheduleType.EveryLastBankingDayOfMonth) {
        if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
        nextPayDate[Calendar.DAY_OF_MONTH] = nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH)
        maxPeriodDate.time = nextPayDate.time
        while (nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) nextPayDate.add(
            Calendar.DATE,
            -1
        )
    }
    if (businessDaysOnly) {
        val date = Calendar.getInstance(locale)
        date.time = nextPayDate.time
        while (date[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || date[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) date.add(
            Calendar.DATE,
            1
        )
        if (date.time.after(maxPeriodDate.time)) {
            date.time = nextPayDate.time
            while (date[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || date[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) date.add(
                Calendar.DATE,
                -1
            )
            if (date.time.before(
                    java.util.Date(
                        lastDate.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
                    )
                )
            ) {
                date.time = nextPayDate.time
            }
        }
        nextPayDate.time = date.time
    }

    return Instant.fromEpochMilliseconds(nextPayDate.timeInMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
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
        Locale.getDefault()
    )
}
