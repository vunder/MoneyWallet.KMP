package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;

import static org.junit.Assert.assertEquals;

public class DateTimeUtilsUnitTest {
    @Test
    public void resetTime_AM() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 9, 10, 10, 11, 54);
        DateTimeUtils.resetTime(calendar);
        assertEquals("2018-10-10T00:00:00.000", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.getTime()));
    }

    @Test
    public void resetTime_PM() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 9, 10, 17, 11, 54);
        DateTimeUtils.resetTime(calendar);
        assertEquals("2018-10-10T00:00:00.000", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.getTime()));
    }
}
