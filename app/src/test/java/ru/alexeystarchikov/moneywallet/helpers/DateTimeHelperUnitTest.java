package ru.alexeystarchikov.moneywallet.helpers;

import org.junit.Assert;
import org.junit.Test;

import java.util.Calendar;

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

}
