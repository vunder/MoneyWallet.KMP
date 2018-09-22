package ru.alexeystarchikov.moneywallet;

import android.support.annotation.Nullable;

import java.util.Calendar;

public class Utils {

    /**
     * Returns true if the string is null or 0-length.
     * @param str the string to be examined
     * @return true if str is null or zero length
     */
    public static boolean isEmpty(@Nullable CharSequence str) {
        return str == null || str.length() == 0;
    }

    public static boolean testChanged(@Nullable CharSequence str1, @Nullable CharSequence str2) {
        return str1 != null && str2 != null &&
                ((isEmpty(str1) && !isEmpty(str2)) ||
                (!isEmpty(str1) && isEmpty(str2)) ||
                !str1.equals(str2));
    }

    public static void resetTime(Calendar calendar) {
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR_OF_DAY, calendar.getActualMinimum(Calendar.HOUR_OF_DAY));
        calendar.set(Calendar.MINUTE, calendar.getActualMinimum(Calendar.MINUTE));
        calendar.set(Calendar.SECOND, calendar.getActualMinimum(Calendar.SECOND));
        calendar.set(Calendar.MILLISECOND, calendar.getActualMinimum(Calendar.MILLISECOND));
    }

}
