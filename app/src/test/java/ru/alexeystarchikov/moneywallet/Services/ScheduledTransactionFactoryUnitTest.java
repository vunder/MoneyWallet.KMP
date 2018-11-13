package ru.alexeystarchikov.moneywallet.Services;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

public class ScheduledTransactionFactoryUnitTest {

    private Locale mLocale;
    private SimpleDateFormat sdf;

    @Before
    public void Setup() {
        mLocale = new Locale("ru", "ru");
        sdf = new SimpleDateFormat("dd.MM.yyyy");
    }

    @Test
    public void getNextPayDate_EveryDay() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("02.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("03.12.2017", sdf.format(date));

        calendar.set(2017, 11, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("01.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryDay_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("04.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("04.12.2017", sdf.format(date));

        calendar.set(2017, 11, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDay, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("01.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 0, 3, false, mLocale);
        Assert.assertEquals("02.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 1, 3, false, mLocale);
        Assert.assertEquals("05.12.2017", sdf.format(date));

        calendar.set(2017, 11, 29);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 1, 13, false, mLocale);
        Assert.assertEquals("11.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNDays_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 0, 3, true, mLocale);
        Assert.assertEquals("04.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 1, 3, true, mLocale);
        Assert.assertEquals("05.12.2017", sdf.format(date));

        calendar.set(2017, 11, 29);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNDays, calendar.getTime(), calendar.getTime(), 1, 13, true, mLocale);
        Assert.assertEquals("11.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryWeek() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("02.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("09.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 2, null, false, mLocale);
        Assert.assertEquals("16.12.2017", sdf.format(date));

        calendar.set(2017, 11, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("07.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryWeek_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 11, 2);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("04.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("11.12.2017", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 2, null, true, mLocale);
        Assert.assertEquals("18.12.2017", sdf.format(date));

        calendar.set(2017, 11, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryWeek, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("08.01.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNWeeks() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 0, 3, false, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 1, 3, false, mLocale);
        Assert.assertEquals("22.02.2018", sdf.format(date));

        calendar.set(2018, 1, 13);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 1, 2, false, mLocale);
        Assert.assertEquals("27.02.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNWeeks_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 0, 3, true, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 1, 3, true, mLocale);
        Assert.assertEquals("22.02.2018", sdf.format(date));

        calendar.set(2018, 1, 13);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNWeeks, calendar.getTime(), calendar.getTime(), 1, 2, true, mLocale);
        Assert.assertEquals("27.02.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryMonth() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));

        calendar.set(2018, 0, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryMonth, calendar.getTime(), calendar.getTime(), 3, null, false, mLocale);
        Assert.assertEquals("30.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryMonth_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));

        calendar.set(2018, 0, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryMonth, calendar.getTime(), calendar.getTime(), 3, null, true, mLocale);
        Assert.assertEquals("30.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNMonths() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 0, 3, false, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 1, 3, false, mLocale);
        Assert.assertEquals("01.05.2018", sdf.format(date));

        calendar.set(2018, 0, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 1, 3, false, mLocale);
        Assert.assertEquals("30.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryNMonths_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 0, 3, true, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 1, 3, true, mLocale);
        Assert.assertEquals("01.05.2018", sdf.format(date));

        calendar.set(2018, 0, 31);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryNMonths, calendar.getTime(), calendar.getTime(), 1, 3, true, mLocale);
        Assert.assertEquals("30.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_LastDayOfEveryMonth() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.LastDayOfEveryMonth, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("28.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.LastDayOfEveryMonth, calendar.getTime(), calendar.getTime(), 1, null , false, mLocale);
        Assert.assertEquals("31.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_LastDayOfEveryMonth_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.LastDayOfEveryMonth, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("28.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.LastDayOfEveryMonth, calendar.getTime(), calendar.getTime(), 1, null , true, mLocale);
        Assert.assertEquals("30.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryYear() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryYear, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryYear, calendar.getTime(), calendar.getTime(), 2, null, false, mLocale);
        Assert.assertEquals("01.02.2020", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryYear_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryYear, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryYear, calendar.getTime(), calendar.getTime(), 2, null, true, mLocale);
        Assert.assertEquals("03.02.2020", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryDaysOfWeek() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("02.02.2018", sdf.format(date));

        //Sat, Sun
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 0, 65, false, mLocale);
        Assert.assertEquals("03.02.2018", sdf.format(date));

        //Tue, Wed
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 0, 12, false, mLocale);
        Assert.assertEquals("06.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 1, 12, false, mLocale);
        Assert.assertEquals("06.02.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryDaysOfWeek_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("02.02.2018", sdf.format(date));

        //Sat, Sun
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 0, 65, true, mLocale);
        Assert.assertEquals("05.02.2018", sdf.format(date));

        //Tue, Wed
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 0, 12, true, mLocale);
        Assert.assertEquals("06.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryDaysOfWeek, calendar.getTime(), calendar.getTime(), 1, 12, true, mLocale);
        Assert.assertEquals("06.02.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));

        calendar.set(2018, 1, 28);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));

        calendar.set(2018, 1, 28);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_FirstWeek() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6, false, mLocale);
        Assert.assertEquals("03.03.2018", sdf.format(date));

        //Sun
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 0, false, mLocale);
        Assert.assertEquals("04.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 0, false, mLocale);
        Assert.assertEquals("04.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_FirstWeek_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6, true, mLocale);
        Assert.assertEquals("05.03.2018", sdf.format(date));

        //Sun
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 0, true, mLocale);
        Assert.assertEquals("05.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 0, true, mLocale);
        Assert.assertEquals("05.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_SecondWeek() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (1 << 8), false, mLocale);
        Assert.assertEquals("10.03.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4 + (1 << 8), false, mLocale);
        Assert.assertEquals("not payed","08.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (1 << 8), false, mLocale);
        Assert.assertEquals("08.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_SecondWeek_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (1 << 8), true, mLocale);
        Assert.assertEquals("12.03.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4 + (1 << 8), true, mLocale);
        Assert.assertEquals("not payed","08.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (1 << 8), true, mLocale);
        Assert.assertEquals("08.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_ThirdWeek() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (2 << 8), false, mLocale);
        Assert.assertEquals("17.03.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4  + (2 << 8), false, mLocale);
        Assert.assertEquals("not payed","15.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (2 << 8), false, mLocale);
        Assert.assertEquals("15.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_ThirdWeek_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (2 << 8), true, mLocale);
        Assert.assertEquals("19.03.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4  + (2 << 8), true, mLocale);
        Assert.assertEquals("not payed","15.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (2 << 8), true, mLocale);
        Assert.assertEquals("15.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_FourthWeek() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (3 << 8), false, mLocale);
        Assert.assertEquals("24.03.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4  + (3 << 8), false, mLocale);
        Assert.assertEquals("not payed","22.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (3 << 8), false, mLocale);
        Assert.assertEquals("22.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_FourthWeek_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (3 << 8), true, mLocale);
        Assert.assertEquals("26.03.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4  + (3 << 8), true, mLocale);
        Assert.assertEquals("not payed","22.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (3 << 8), true, mLocale);
        Assert.assertEquals("22.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_LastWeek() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (4 << 8), false, mLocale);
        Assert.assertEquals("24.03.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4  + (4 << 8), false, mLocale);
        Assert.assertEquals("not payed","22.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (4 << 8), false, mLocale);
        Assert.assertEquals("22.03.2018", sdf.format(date));

        //Tue
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 2  + (4 << 8), false, mLocale);
        Assert.assertEquals("not payed","27.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 2 + (4 << 8), false, mLocale);
        Assert.assertEquals("27.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EverySomeDayOfWeekOfMonth_LastWeek_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);

        //Sat
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 6 + (4 << 8), true, mLocale);
        Assert.assertEquals("02.04.2018", sdf.format(date));

        //Thu
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 4  + (4 << 8), true, mLocale);
        Assert.assertEquals("not payed","22.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 4 + (4 << 8), true, mLocale);
        Assert.assertEquals("29.03.2018", sdf.format(date));

        //Tue
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 0, 2  + (4 << 8), true, mLocale);
        Assert.assertEquals("not payed","27.02.2018", sdf.format(date));
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EverySomeDayOfWeekOfMonth, calendar.getTime(), calendar.getTime(), 1, 2 + (4 << 8), true, mLocale);
        Assert.assertEquals("27.03.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryFirstBankingDayOfMonth() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryFirstBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryFirstBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));

        calendar.set(2018, 2, 2);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryFirstBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("02.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryFirstBankingDayOfMonth_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryFirstBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("01.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryFirstBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("01.03.2018", sdf.format(date));

        calendar.set(2018, 2, 2);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryFirstBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("02.04.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryLastBankingDayOfMonth() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 0, null, false, mLocale);
        Assert.assertEquals("28.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("30.03.2018", sdf.format(date));

        calendar.set(2018, 2, 2);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("30.04.2018", sdf.format(date));

        calendar.set(2018, 4, 2);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, false, mLocale);
        Assert.assertEquals("29.06.2018", sdf.format(date));
    }

    @Test
    public void getNextPayDate_EveryLastBankingDayOfMonth_BusinessDays() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 1, 1);
        Date date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 0, null, true, mLocale);
        Assert.assertEquals("28.02.2018", sdf.format(date));

        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("30.03.2018", sdf.format(date));

        calendar.set(2018, 2, 2);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("30.04.2018", sdf.format(date));

        calendar.set(2018, 4, 2);
        date = ScheduledTransactionFactory.getNextPayDate(ScheduleType.EveryLastBankingDayOfMonth, calendar.getTime(), calendar.getTime(), 1, null, true, mLocale);
        Assert.assertEquals("29.06.2018", sdf.format(date));
    }

    @Test
    public void isNothingToExecute_false() {
        ScheduledTransaction scheduledTransaction = new ScheduledTransaction();

        scheduledTransaction.setType(ScheduleType.EveryDay);
        Assert.assertFalse(ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction));

        scheduledTransaction.setRepeatCount(10);
        Assert.assertFalse(ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction));

        scheduledTransaction.setPayedCount(6);
        Assert.assertFalse(ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction));
    }

    @Test
    public void isNothingToExecute_true() {
        ScheduledTransaction scheduledTransaction = new ScheduledTransaction();

        scheduledTransaction.setType(ScheduleType.Once);
        Assert.assertTrue(ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction));

        scheduledTransaction.setType(ScheduleType.EveryDay);
        scheduledTransaction.setRepeatCount(7);
        scheduledTransaction.setPayedCount(7);
        Assert.assertTrue(ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction));

        scheduledTransaction.setPayedCount(10);
        Assert.assertTrue(ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction));

        scheduledTransaction.setType(ScheduleType.Once);
        Assert.assertTrue(ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction));
    }

}
