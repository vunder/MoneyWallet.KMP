package ru.alexeystarchikov.moneywallet.helpers;

import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import static org.junit.Assert.assertEquals;

public class ReviewHelperUnitTest {

    private Locale mLocale;

    @Before
    public void setup() {
        mLocale = new Locale("ru", "ru");
    }

    @Test
    public void rangeWeeklyBudget() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 2, 11);
        ReviewHelper helper = new ReviewHelper(mLocale, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong week start", "05/03/2018", sdf.format(helper.getWeekStart()));
        assertEquals("Wrong week end", "12/03/2018", sdf.format(helper.getWeekEnd()));
    }

    @Test
    public void rangeWeeklyBudget_en_US() {
        mLocale = new Locale("en", "us");
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2019, 1, 21);
        ReviewHelper helper = new ReviewHelper(mLocale, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong week start", "17/02/2019", sdf.format(helper.getWeekStart()));
        assertEquals("Wrong week end", "24/02/2019", sdf.format(helper.getWeekEnd()));
    }

}
