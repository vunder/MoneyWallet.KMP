package ru.alexeystarchikov.moneywallet.Services;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

public class ScheduledTransactionFactory {

    public static Date getNextPayDate(ScheduleType type, Date startDate, Date lastDate, int payedCount,
                                      Integer repeatPeriod, boolean businessDaysOnly, Locale locale) {
        Calendar nextPayDate = Calendar.getInstance(locale);
        nextPayDate.setTime(lastDate);
        Calendar maxPeriodDate = Calendar.getInstance(locale);
        maxPeriodDate.set(Calendar.DATE, maxPeriodDate.getMaximum(Calendar.DATE));
        Calendar startCalendar = Calendar.getInstance(locale);
        startCalendar.setTime(startDate);
        if (type == ScheduleType.EveryDay) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.DATE, 1);
        } else if (type == ScheduleType.EveryNDays) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.DATE, repeatPeriod != null ? repeatPeriod : 1);
        } else if (type == ScheduleType.EveryWeek) {
            startCalendar.add(Calendar.DATE, 7 * payedCount);
            nextPayDate.setTime(startCalendar.getTime());
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.add(Calendar.DATE, 7 - nextPayDate.get(Calendar.DAY_OF_WEEK) + nextPayDate.getFirstDayOfWeek());
        } else if (type == ScheduleType.EveryNWeeks) {
            startCalendar.add(Calendar.DATE, 7 * (repeatPeriod != null ? repeatPeriod : 1) * payedCount);
            nextPayDate.setTime(startCalendar.getTime());
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.add(Calendar.DATE, 7 - nextPayDate.get(Calendar.DAY_OF_WEEK) + nextPayDate.getFirstDayOfWeek());
        } else if (type == ScheduleType.EveryMonth) {
            startCalendar.add(Calendar.MONTH, payedCount);
            nextPayDate.setTime(startCalendar.getTime());
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.set(Calendar.DAY_OF_MONTH, maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH));
        } else if (type == ScheduleType.EveryNMonths) {
            startCalendar.add(Calendar.MONTH, (repeatPeriod != null ? repeatPeriod : 1) * payedCount);
            nextPayDate.setTime(startCalendar.getTime());
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.set(Calendar.DAY_OF_MONTH, maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH));
        } else if (type == ScheduleType.LastDayOfEveryMonth) {
            //Getting month of next payment
            if (payedCount > 0)
                nextPayDate.add(Calendar.MONTH, 1);
            nextPayDate.set(Calendar.DATE, nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH));
            maxPeriodDate.setTime(nextPayDate.getTime());
        } else if (type == ScheduleType.EveryYear) {
            startCalendar.add(Calendar.YEAR, payedCount);
            nextPayDate.setTime(startCalendar.getTime());
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.set(Calendar.DAY_OF_MONTH, maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH));
        } else if (type == ScheduleType.EveryDaysOfWeek) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.DATE, 1);
            if (repeatPeriod != null) {
                while (true){
                    int shift = 1 << (nextPayDate.get(Calendar.DAY_OF_WEEK) - 1);
                    if ((repeatPeriod & shift) == 0) {
                        nextPayDate.add(Calendar.DATE, 1);
                    } else {
                        break;
                    }
                }
            }
            //TODO: Add maxPeriodDate or override workingDaysOnly calculation
        } else if (type == ScheduleType.EverySomeDayOfWeekOfMonth) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.MONTH, 1);
            nextPayDate.set(Calendar.AM_PM, startCalendar.get(Calendar.AM_PM));
            nextPayDate.set(Calendar.HOUR_OF_DAY, startCalendar.get(Calendar.HOUR_OF_DAY));
            nextPayDate.set(Calendar.MINUTE, startCalendar.get(Calendar.MINUTE));
            nextPayDate.set(Calendar.SECOND, startCalendar.get(Calendar.SECOND));
            nextPayDate.set(Calendar.MILLISECOND, startCalendar.get(Calendar.MILLISECOND));
            nextPayDate.set(Calendar.DAY_OF_MONTH, 1);
            if (repeatPeriod != null) {
                int dayOfWeek = repeatPeriod & 0xff;
                int weekNumber = (repeatPeriod >> 8) & 0xff;
                switch (weekNumber) {
                    case 0:
                        while ((nextPayDate.get(Calendar.DAY_OF_WEEK) - 1) != dayOfWeek)
                            nextPayDate.add(Calendar.DATE, 1);
                        break;
                    case 1:
                    case 2:
                    case 3:
                        //Shifting to the next week
                        int weeksShift = weekNumber;
                        if (nextPayDate.get(Calendar.DAY_OF_WEEK) != nextPayDate.getFirstDayOfWeek() || dayOfWeek > (nextPayDate.get(Calendar.DAY_OF_WEEK) - 1)) {
                            if (nextPayDate.get(Calendar.DAY_OF_WEEK) != nextPayDate.getFirstDayOfWeek()) {
                                --weeksShift;
                                nextPayDate.add(Calendar.DATE, (7 - (nextPayDate.get(Calendar.DAY_OF_WEEK) - nextPayDate.getFirstDayOfWeek())) % 7);
                            }
                        }
                        nextPayDate.add(Calendar.DATE, 7 * weeksShift);
                        while ((nextPayDate.get(Calendar.DAY_OF_WEEK) - 1) != dayOfWeek)
                            nextPayDate.add(Calendar.DATE, 1);
                        break;
                    default:
                        nextPayDate.set(Calendar.DAY_OF_MONTH, nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH));
                        while ((nextPayDate.get(Calendar.DAY_OF_WEEK) - 1) != dayOfWeek)
                            nextPayDate.add(Calendar.DATE, -1);
                        break;
                }
            }
        } else if (type == ScheduleType.EveryFirstBankingDayOfMonth) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.MONTH, 1);
            nextPayDate.set(Calendar.AM_PM, startCalendar.get(Calendar.AM_PM));
            nextPayDate.set(Calendar.HOUR_OF_DAY, startCalendar.get(Calendar.HOUR_OF_DAY));
            nextPayDate.set(Calendar.MINUTE, startCalendar.get(Calendar.MINUTE));
            nextPayDate.set(Calendar.SECOND, startCalendar.get(Calendar.SECOND));
            nextPayDate.set(Calendar.MILLISECOND, startCalendar.get(Calendar.MILLISECOND));
            nextPayDate.set(Calendar.DAY_OF_MONTH, 1);
            while (nextPayDate.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || nextPayDate.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY)
                nextPayDate.add(Calendar.DATE, 1);
        } else if (type == ScheduleType.EveryLastBankingDayOfMonth) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.MONTH, 1);
            nextPayDate.set(Calendar.DAY_OF_MONTH, nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH));
            maxPeriodDate.setTime(nextPayDate.getTime());
            while (nextPayDate.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || nextPayDate.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY)
                nextPayDate.add(Calendar.DATE, -1);
        }

        if (businessDaysOnly) {
            Calendar date = Calendar.getInstance(locale);
            date.setTime(nextPayDate.getTime());
            while (date.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || date.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY)
                date.add(Calendar.DATE, 1);
            if (date.getTime().after(maxPeriodDate.getTime())) {
                date.setTime(nextPayDate.getTime());
                while (date.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || date.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY)
                    date.add(Calendar.DATE, -1);
                if (date.getTime().before(lastDate)) {
                    date.setTime(nextPayDate.getTime());
                }
            }
            nextPayDate.setTime(date.getTime());
        }

        return nextPayDate.getTime();
    }

    public static Date getNextPayDate(ScheduleType type, Date startDate, Date lastDate, int payedCount,
                                      Integer repeatPeriod, boolean businessDaysOnly) {
        return getNextPayDate(type, startDate, lastDate, payedCount, repeatPeriod, businessDaysOnly, Locale.getDefault());
    }

    public static Date getNextPayDate(ScheduledTransaction scheduledTransaction, Locale locale) {
        return getNextPayDate(
                scheduledTransaction.getType(),
                scheduledTransaction.getDate(),
                scheduledTransaction.getNextPayDate(),
                scheduledTransaction.getPayedCount(),
                scheduledTransaction.getRepeatPeriod(),
                scheduledTransaction.isBusinessDaysOnly(),
                locale
        );
    }

    public static Date getNextPayDate(ScheduledTransaction scheduledTransaction) {
        return getNextPayDate(scheduledTransaction, Locale.getDefault());
    }

    public static Date getNextPayDate(ScheduledTransaction scheduledTransaction, Date lastPayedDate, Locale locale) {
        return getNextPayDate(
                scheduledTransaction.getType(),
                scheduledTransaction.getDate(),
                lastPayedDate,
                scheduledTransaction.getPayedCount(),
                scheduledTransaction.getRepeatPeriod(),
                scheduledTransaction.isBusinessDaysOnly(),
                locale
        );
    }

    public static Date getNextPayDate(ScheduledTransaction scheduledTransaction, Date lastPayedDate) {
        return getNextPayDate(scheduledTransaction, lastPayedDate, Locale.getDefault());
    }

    public static boolean isNothingToExecute(ScheduledTransaction scheduledTransaction) {
        return scheduledTransaction.getType() == ScheduleType.Once ||
                (
                        scheduledTransaction.getRepeatCount() != null &&
                        scheduledTransaction.getPayedCount() >= scheduledTransaction.getRepeatCount()
                );
    }

}
