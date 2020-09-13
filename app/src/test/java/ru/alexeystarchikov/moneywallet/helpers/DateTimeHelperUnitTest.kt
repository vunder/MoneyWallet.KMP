package ru.alexeystarchikov.moneywallet.helpers;

import org.junit.Assert;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;

import static org.junit.Assert.assertEquals;

/**
 * Created by alexe on 31.10.2017.
 */

public class DateTimeHelperUnitTest {

    @Test
    public void getYear_date2017() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 01, 01);
        Assert.assertEquals(2017, DateTimeHelper.getYear(calendar.getTime()));
    }

    @Test
    public void getYear_date2016() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 3, 20);
        Assert.assertEquals(2016, DateTimeHelper.getYear(calendar.getTime()));
    }

    @Test
    public void resetTime_AM() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 9, 10, 10, 11, 54);
        DateTimeHelper.resetTime(calendar);
        assertEquals("2018-10-10T00:00:00.000", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.getTime()));
    }

    @Test
    public void resetTime_PM() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 9, 10, 17, 11, 54);
        DateTimeHelper.resetTime(calendar);
        assertEquals("2018-10-10T00:00:00.000", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.getTime()));
    }
}
