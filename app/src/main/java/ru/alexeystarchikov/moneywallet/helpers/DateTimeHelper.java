package ru.alexeystarchikov.moneywallet.helpers;

import java.util.Calendar;
import java.util.Date;

/**
 * Created by alexe on 31.10.2017.
 */

public final class DateTimeHelper {

    public static int getYear() {
        return getYear(Calendar.getInstance().getTime());
    }

    public static int getYear(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int year = calendar.get(Calendar.YEAR);
        return year;
    }

}
