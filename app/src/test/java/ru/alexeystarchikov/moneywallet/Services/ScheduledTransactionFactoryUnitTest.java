package ru.alexeystarchikov.moneywallet.Services;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import ru.alexeystarchikov.moneywallet.Models.ScheduleType;

public class ScheduledTransactionFactoryUnitTest {

    private SimpleDateFormat sdf;

    @Before
    public void Setup() {
        sdf = new SimpleDateFormat("dd.MM.yyyy");
    }

    @Test
    public void getNextPayDate_EveryDay() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 0, null, false);
        Assert.assertEquals("!!!", "02.12.2017", sdf.format(calendar.getTime()));
        Assert.assertEquals("02.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 1, null, false);
        Assert.assertEquals("03.12.2017", sdf.format(date));

        calendar.set(2017, 11, 31);
        date = date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 1, null, false);
        Assert.assertEquals("01.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNDays() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 0, 3, false);
        Assert.assertEquals("02.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 1, 3, false);
        Assert.assertEquals("05.12.2017", sdf.format(date));

        calendar.set(2017, 11, 29);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 1, 13, false);
        Assert.assertEquals("11.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryWeek() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 0, null, false);
        Assert.assertEquals("02.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 1, null, false);
        Assert.assertEquals("09.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 2, null, false);
        Assert.assertEquals("16.12.2017", sdf.format(date));

        calendar.set(2017, 11, 31);
        date = date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 1, null, false);
        Assert.assertEquals("07.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNWeeks() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 0, 3, false);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 1, 3, false);
        Assert.assertEquals("22.02.2018", sdf.format(date));

        calendar.set(2018, 1, 13);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 1, 2, false);
        Assert.assertEquals("27.02.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryMonth() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryMonth, calendar.getTime(), calendar.getTime(), 1, null, false);
        Assert.assertEquals("01.03.2018", sdf.format(date));

        calendar.set(2018, 0, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryMonth, calendar.getTime(), calendar.getTime(), 3, null, false);
        Assert.assertEquals("30.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNMonths() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 0, 3, false);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 1, 3, false);
        Assert.assertEquals("01.05.2018", sdf.format(date));

        calendar.set(2018, 0, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 1, 3, false);
        Assert.assertEquals("30.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_LastDayOfEveryMonth() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.LastDayOfEveryMonth, calendar.getTime(), calendar.getTime(), 0, null, false);
        Assert.assertEquals("28.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.LastDayOfEveryMonth, calendar.getTime(), calendar.getTime(), 1, null , false);
        Assert.assertEquals("31.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryYear() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryYear, calendar.getTime(), calendar.getTime(), 0, null, false);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryYear, calendar.getTime(), calendar.getTime(), 2, null, false);
        Assert.assertEquals("01.02.2020", sdf.format(date));
    }

}
