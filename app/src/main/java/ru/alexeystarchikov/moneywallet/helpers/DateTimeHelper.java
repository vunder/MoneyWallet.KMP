package ru.alexeystarchikov.moneywallet.helpers;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateTimeHelper {
    public static int getYear() {
        return getYear(Calendar.getInstance(Locale.getDefault()).getTime());
    }

    public static int getYear(Date date) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(date);
        return calendar.get(Calendar.YEAR);
    }

    public static void resetTime(Calendar calendar) {
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR_OF_DAY, calendar.getActualMinimum(Calendar.HOUR_OF_DAY));
        calendar.set(Calendar.MINUTE, calendar.getActualMinimum(Calendar.MINUTE));
        calendar.set(Calendar.SECOND, calendar.getActualMinimum(Calendar.SECOND));
        calendar.set(Calendar.MILLISECOND, calendar.getActualMinimum(Calendar.MILLISECOND));
    }
}
