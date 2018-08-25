package ru.alexeystarchikov.moneywallet.Reports.Models;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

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
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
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
        calendar.set(Calendar.HOUR_OF_DAY, calendar.getActualMinimum(Calendar.HOUR_OF_DAY));
        calendar.set(Calendar.MINUTE, calendar.getActualMinimum(Calendar.MINUTE));
        calendar.set(Calendar.SECOND, calendar.getActualMinimum(Calendar.SECOND));
        calendar.set(Calendar.MILLISECOND, calendar.getActualMinimum(Calendar.MILLISECOND));
        dates[0] = calendar.getTime();
    }
}
