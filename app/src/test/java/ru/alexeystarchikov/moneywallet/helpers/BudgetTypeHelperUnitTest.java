package ru.alexeystarchikov.moneywallet.helpers;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;

import ru.alexeystarchikov.moneywallet.Models.BudgetType;

import static org.junit.Assert.assertEquals;

/**
 * Created by alexe on 13.10.2017.
 */

public class BudgetTypeHelperUnitTest {

    @Test
    public void dateMonthlyRangeForDate_Oct2017() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("01/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("31/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Feb2017() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 1, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("01/02/2017", sdf.format(helper.getDateStart()));
        assertEquals("28/02/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_3_30() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 3, 30, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("03/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("30/04/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_29_3() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 29, 3, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("29/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("03/05/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_15_10() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 15, 10, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("15/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("10/05/2016", sdf.format(helper.getDateEnd()));
    }

}
