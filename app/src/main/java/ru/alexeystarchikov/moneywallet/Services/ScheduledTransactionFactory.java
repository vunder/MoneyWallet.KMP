package ru.alexeystarchikov.moneywallet.Services;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

public class ScheduledTransactionFactory {

    public static Date getNextPayDate(ScheduleType type, Date startDate, Date lastDate, int payedCount,
                                      Integer repeatPeriod, boolean businessDaysOnly) {
        Calendar nextPayDate = Calendar.getInstance(Locale.getDefault());
        nextPayDate.setTime(lastDate);
        Calendar maxPeriodDate = Calendar.getInstance(Locale.getDefault());
        maxPeriodDate.set(Calendar.DATE, maxPeriodDate.getMaximum(Calendar.DATE));
        if (type == ScheduleType.EveryDay) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.DATE, 1);
        } else if (type == ScheduleType.EveryNDays) {
            if (payedCount > 0)
                nextPayDate.add(Calendar.DATE, repeatPeriod != null ? repeatPeriod : 1);
        } else if (type == ScheduleType.EveryWeek) {
            nextPayDate.add(Calendar.DATE, 7 * payedCount);
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.add(Calendar.DATE, 7 - nextPayDate.get(Calendar.DAY_OF_WEEK) + nextPayDate.getFirstDayOfWeek());
        } else if (type == ScheduleType.EveryNWeeks) {
            nextPayDate.add(Calendar.DATE, 7 * (repeatPeriod != null ? repeatPeriod : 1) * payedCount);
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.add(Calendar.DATE, 7 - nextPayDate.get(Calendar.DAY_OF_WEEK) + nextPayDate.getFirstDayOfWeek());
        } else if (type == ScheduleType.EveryMonth) {
            nextPayDate.add(Calendar.MONTH, payedCount);
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.set(Calendar.DAY_OF_MONTH, maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH));
        } else if (type == ScheduleType.EveryNMonths) {
            nextPayDate.add(Calendar.MONTH, (repeatPeriod != null ? repeatPeriod : 1) * payedCount);
            maxPeriodDate.setTime(nextPayDate.getTime());
            maxPeriodDate.set(Calendar.DAY_OF_MONTH, maxPeriodDate.getActualMaximum(Calendar.DAY_OF_MONTH));
        } else if (type == ScheduleType.LastDayOfEveryMonth) {
            //Getting month of next payment
            if (payedCount > 0)
                nextPayDate.add(Calendar.MONTH, 1);
            nextPayDate.set(Calendar.DATE, nextPayDate.getActualMaximum(Calendar.DAY_OF_MONTH));
            maxPeriodDate.setTime(nextPayDate.getTime());
        } else if (type == ScheduleType.EveryYear) {
            nextPayDate.add(Calendar.YEAR, payedCount);
            maxPeriodDate.setTime(nextPayDate.getTime());
        }

        return nextPayDate.getTime();
    }

}
