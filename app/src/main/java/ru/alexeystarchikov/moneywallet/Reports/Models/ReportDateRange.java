package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;

public enum ReportDateRange {
    Months1,
    PrevMonth,
    Months3,
    HalfYear,
    Year,
    Custom,
    AllTheTime;

    public void getDates(Date[] dates) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        getDates(calendar, dates);
    }

    public void getDates(Date date, Date[] dates) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(date);
        getDates(calendar, dates);
    }

    private void getDates(Calendar calendar, Date[] dates) {
        DateTimeHelper.resetTime(calendar);
        calendar.add(Calendar.DATE, 1);
        calendar.add(Calendar.MILLISECOND, -1);
        if (this == ReportDateRange.Months1) {
            calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
            dates[1] = calendar.getTime();
        } else if (this == ReportDateRange.PrevMonth) {
            calendar.add(Calendar.MONTH, -1);
            calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
            dates[1] = calendar.getTime();
        } else if (this == ReportDateRange.Months3) {
            calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
            dates[1] = calendar.getTime();
            calendar.add(Calendar.MONTH, -2);
        } else if (this == ReportDateRange.HalfYear) {
            calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
            dates[1] = calendar.getTime();
            calendar.add(Calendar.MONTH, -5);
        } else if (this == ReportDateRange.Year) {
            calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
            dates[1] = calendar.getTime();
            calendar.add(Calendar.MONTH, -11);
        }
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        DateTimeHelper.resetTime(calendar);
        dates[0] = calendar.getTime();
    }
}
