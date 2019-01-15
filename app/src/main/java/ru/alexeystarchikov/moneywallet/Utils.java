package ru.alexeystarchikov.moneywallet;

import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Calendar;

public class Utils {

    public static boolean valueChanged(@Nullable BigDecimal value1, @Nullable BigDecimal value2) {
        boolean empty1 = value1 == null;
        boolean empty2 = value2 == null;
        return (empty1 && !empty2) ||
                (!empty1 && empty2) ||
                (!empty1 && /*!empty2 &&*/ value1.compareTo(value2) != 0);
    }

    public static boolean valueChanged(@Nullable Integer value1, @Nullable Integer value2) {
        boolean empty1 = value1 == null;
        boolean empty2 = value2 == null;
        return (empty1 && !empty2) ||
                (!empty1 && empty2) ||
                (!empty1 && /*!empty2 &&*/ value1.compareTo(value2) != 0);
    }

    public static void resetTime(Calendar calendar) {
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR_OF_DAY, calendar.getActualMinimum(Calendar.HOUR_OF_DAY));
        calendar.set(Calendar.MINUTE, calendar.getActualMinimum(Calendar.MINUTE));
        calendar.set(Calendar.SECOND, calendar.getActualMinimum(Calendar.SECOND));
        calendar.set(Calendar.MILLISECOND, calendar.getActualMinimum(Calendar.MILLISECOND));
    }

}
