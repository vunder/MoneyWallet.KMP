package ru.alexeystarchikov.moneywallet.helpers;

import org.junit.Test;

import java.util.Calendar;

/**
 * Created by alexe on 29.10.2017.
 */

public class MemoTemplatesHelperUnitTest {

    @Test
    public void replaceTemplate_day() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 13);
        //assertEquals("some 13 value", MemoTemplatesHelper.processTemplates(null, "some {DAY} value", calendar.getTime()));
    }

    @Test
    public void replaceTemplate_month() {

    }

    @Test
    public void replaceTemplate_year() {

    }

    @Test
    public void replaceTemplate_date() {

    }

    @Test
    public void replaceTemplate_time() {

    }

    @Test
    public void replaceTemplate_month_year() {

    }

}
