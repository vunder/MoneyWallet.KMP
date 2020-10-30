package ru.alexeystarchikov.moneywallet.services

import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.util.*

object ScheduledTransactionFactory {
    @JvmStatic
    fun getNextPayDate(type: ScheduleType?, startDate: Date, lastDate: Date, payedCount: Int,
                       repeatPeriod: Int?, businessDaysOnly: Boolean, locale: Locale): Date {
        val nextPayDate = Calendar.getInstance(locale)
        nextPayDate.time = lastDate
        val maxPeriodDate = Calendar.getInstance(locale)
        maxPeriodDate[Calendar.DATE] = maxPeriodDate.getMaximum(Calendar.DATE)
        val startCalendar = Calendar.getInstance(locale)
        startCalendar.time = startDate
        if (type === ScheduleType.EveryDay) {
            if (payedCount > 0) nextPayDate.add(Calendar.DATE, 1)
        } else if (type === ScheduleType.EveryNDays) {
            if (payedCount > 0) nextPayDate.add(Calendar.DATE, repeatPeriod ?: 1)
        } else if (type === ScheduleType.EveryWeek) {
            startCalendar.add(Calendar.DATE, 7 * payedCount)
            nextPayDate.time = startCalendar.time
            maxPeriodDate.time = nextPayDate.time
            maxPeriodDate.add(Calendar.DATE, 7 - nextPayDate[Calendar.DAY_OF_WEEK] + nextPayDate.firstDayOfWeek)
        } else if (type === ScheduleType.EveryNWeeks) {
            startCalendar.add(Calendar.DATE, 7 * (repeatPeriod ?: 1) * payedCount)
            nextPayDate.time = startCalendar.time
            maxPeriodDate.time = nextPayDate.time
            maxPeriodDate.add(Calendar.DATE, 7 - nextPayDate[Calendar.DAY_OF_WEEK] + nextPayDate.firstDayOfWeek)
        } else if (type === ScheduleType.EveryMonth) {
            startCalendar.add(Calendar.MONTH, payedCount)
            nextPayDate.time = startCalendar.time
            maxPeriodDate.time = nextPayDate.time
            maxPeriodDate[Calendar.DAY_OF_MONTH] = maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH)
        } else if (type === ScheduleType.EveryNMonths) {
            startCalendar.add(Calendar.MONTH, (repeatPeriod ?: 1) * payedCount)
            nextPayDate.time = startCalendar.time
            maxPeriodDate.time = nextPayDate.time
            maxPeriodDate[Calendar.DAY_OF_MONTH] = maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH)
        } else if (type === ScheduleType.LastDayOfEveryMonth) {
            //Getting month of next payment
            if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
            nextPayDate[Calendar.DATE] = nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH)
            maxPeriodDate.time = nextPayDate.time
        } else if (type === ScheduleType.EveryYear) {
            startCalendar.add(Calendar.YEAR, payedCount)
            nextPayDate.time = startCalendar.time
            maxPeriodDate.time = nextPayDate.time
            maxPeriodDate[Calendar.DAY_OF_MONTH] = maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH)
        } else if (type === ScheduleType.EveryDaysOfWeek) {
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
        } else if (type === ScheduleType.EverySomeDayOfWeekOfMonth) {
            if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
            nextPayDate[Calendar.AM_PM] = startCalendar[Calendar.AM_PM]
            nextPayDate[Calendar.HOUR_OF_DAY] = startCalendar[Calendar.HOUR_OF_DAY]
            nextPayDate[Calendar.MINUTE] = startCalendar[Calendar.MINUTE]
            nextPayDate[Calendar.SECOND] = startCalendar[Calendar.SECOND]
            nextPayDate[Calendar.MILLISECOND] = startCalendar[Calendar.MILLISECOND]
            nextPayDate[Calendar.DAY_OF_MONTH] = 1
            if (repeatPeriod != null) {
                val dayOfWeek = repeatPeriod and 0xff
                val weekNumber = repeatPeriod shr 8 and 0xff
                when (weekNumber) {
                    0 -> while (nextPayDate[Calendar.DAY_OF_WEEK] - 1 != dayOfWeek) nextPayDate.add(Calendar.DATE, 1)
                    1, 2, 3 -> {
                        //Shifting to the next week
                        var weeksShift = weekNumber
                        if (nextPayDate[Calendar.DAY_OF_WEEK] != nextPayDate.firstDayOfWeek || dayOfWeek > nextPayDate[Calendar.DAY_OF_WEEK] - 1) {
                            if (nextPayDate[Calendar.DAY_OF_WEEK] != nextPayDate.firstDayOfWeek) {
                                --weeksShift
                                nextPayDate.add(Calendar.DATE, (7 - (nextPayDate[Calendar.DAY_OF_WEEK] - nextPayDate.firstDayOfWeek)) % 7)
                            }
                        }
                        nextPayDate.add(Calendar.DATE, 7 * weeksShift)
                        while (nextPayDate[Calendar.DAY_OF_WEEK] - 1 != dayOfWeek) nextPayDate.add(Calendar.DATE, 1)
                    }
                    else -> {
                        nextPayDate[Calendar.DAY_OF_MONTH] = nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH)
                        while (nextPayDate[Calendar.DAY_OF_WEEK] - 1 != dayOfWeek) nextPayDate.add(Calendar.DATE, -1)
                    }
                }
            }
        } else if (type === ScheduleType.EveryFirstBankingDayOfMonth) {
            if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
            nextPayDate[Calendar.AM_PM] = startCalendar[Calendar.AM_PM]
            nextPayDate[Calendar.HOUR_OF_DAY] = startCalendar[Calendar.HOUR_OF_DAY]
            nextPayDate[Calendar.MINUTE] = startCalendar[Calendar.MINUTE]
            nextPayDate[Calendar.SECOND] = startCalendar[Calendar.SECOND]
            nextPayDate[Calendar.MILLISECOND] = startCalendar[Calendar.MILLISECOND]
            nextPayDate[Calendar.DAY_OF_MONTH] = 1
            while (nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) nextPayDate.add(Calendar.DATE, 1)
        } else if (type === ScheduleType.EveryLastBankingDayOfMonth) {
            if (payedCount > 0) nextPayDate.add(Calendar.MONTH, 1)
            nextPayDate[Calendar.DAY_OF_MONTH] = nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH)
            maxPeriodDate.time = nextPayDate.time
            while (nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || nextPayDate[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) nextPayDate.add(Calendar.DATE, -1)
        }
        if (businessDaysOnly) {
            val date = Calendar.getInstance(locale)
            date.time = nextPayDate.time
            while (date[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || date[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) date.add(Calendar.DATE, 1)
            if (date.time.after(maxPeriodDate.time)) {
                date.time = nextPayDate.time
                while (date[Calendar.DAY_OF_WEEK] == Calendar.SATURDAY || date[Calendar.DAY_OF_WEEK] == Calendar.SUNDAY) date.add(Calendar.DATE, -1)
                if (date.time.before(lastDate)) {
                    date.time = nextPayDate.time
                }
            }
            nextPayDate.time = date.time
        }
        return nextPayDate.time
    }

    @JvmStatic
    fun getNextPayDate(type: ScheduleType?, startDate: Date, lastDate: Date, payedCount: Int,
                       repeatPeriod: Int?, businessDaysOnly: Boolean): Date {
        return getNextPayDate(type, startDate, lastDate, payedCount, repeatPeriod, businessDaysOnly, Locale.getDefault())
    }

    fun getNextPayDate(scheduledTransaction: ScheduledTransaction, locale: Locale): Date {
        return getNextPayDate(
                scheduledTransaction.type,
                scheduledTransaction.date,
                scheduledTransaction.nextPayDate,
                scheduledTransaction.payedCount,
                scheduledTransaction.repeatPeriod,
                scheduledTransaction.isBusinessDaysOnly,
                locale
        )
    }

    @JvmStatic
    fun getNextPayDate(scheduledTransaction: ScheduledTransaction): Date {
        return getNextPayDate(scheduledTransaction, Locale.getDefault())
    }

    fun getNextPayDate(scheduledTransaction: ScheduledTransaction, lastPayedDate: Date, locale: Locale): Date {
        return getNextPayDate(
                scheduledTransaction.type,
                scheduledTransaction.date,
                lastPayedDate,
                scheduledTransaction.payedCount,
                scheduledTransaction.repeatPeriod,
                scheduledTransaction.isBusinessDaysOnly,
                locale
        )
    }

    @JvmStatic
    fun getNextPayDate(scheduledTransaction: ScheduledTransaction, lastPayedDate: Date): Date {
        return getNextPayDate(scheduledTransaction, lastPayedDate, Locale.getDefault())
    }

    @JvmStatic
    fun isNothingToExecute(scheduledTransaction: ScheduledTransaction): Boolean {
        return scheduledTransaction.type === ScheduleType.Once ||
                scheduledTransaction.repeatCount != null &&
                scheduledTransaction.payedCount >= scheduledTransaction.repeatCount!!
    }
}
