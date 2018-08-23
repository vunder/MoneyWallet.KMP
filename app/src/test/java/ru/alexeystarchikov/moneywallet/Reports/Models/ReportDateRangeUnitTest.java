package ru.alexeystarchikov.moneywallet.Reports.Models;

import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import static org.junit.Assert.assertEquals;

public class ReportDateRangeUnitTest {

    private Locale mLocale;
    private SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
    private Calendar calendar;

    @Before
    public void setup() {
        mLocale = new Locale("ru", "ru");
        calendar = Calendar.getInstance(mLocale);
    }

    @Test
    public void month1() throws Exception {
        calendar.set(2018, 7, 23);
        Date[] dates = new Date[2];
        ReportDateRange.Months1.getDates(calendar.getTime(), dates);
        assertEquals("Wrong start date", "01/08/2018", sdf.format(dates[0]));
        assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]));
    }

    @Test
    public void prevMonth() throws Exception {
        calendar.set(2018, 7, 23);
        Date[] dates = new Date[2];
        ReportDateRange.PrevMonth.getDates(calendar.getTime(), dates);
        assertEquals("Wrong start date", "01/07/2018", sdf.format(dates[0]));
        assertEquals("Wrong end date", "31/07/2018", sdf.format(dates[1]));
    }

    @Test
    public void months3() throws Exception {
        calendar.set(2018, 7, 23);
        Date[] dates = new Date[2];
        ReportDateRange.Months3.getDates(calendar.getTime(), dates);
        assertEquals("Wrong start date", "01/06/2018", sdf.format(dates[0]));
        assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]));
    }

    @Test
    public void halfYear() throws Exception {
        calendar.set(2018, 7, 23);
        Date[] dates = new Date[2];
        ReportDateRange.HalfYear.getDates(calendar.getTime(), dates);
        assertEquals("Wrong start date", "01/03/2018", sdf.format(dates[0]));
        assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]));
    }

    @Test
    public void year() throws Exception {
        calendar.set(2018, 7, 23);
        Date[] dates = new Date[2];
        ReportDateRange.Year.getDates(calendar.getTime(), dates);
        assertEquals("Wrong start date", "01/09/2017", sdf.format(dates[0]));
        assertEquals("Wrong end date", "31/08/2018", sdf.format(dates[1]));
    }

}
