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
    public void dateWeeklyRangeForDate_13Oct2017_1_6() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 1, 6, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "09/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "14/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_13Oct2017_1_4() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 1, 4, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "09/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "12/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_13Oct2017_4_1() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 4, 1, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "12/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "16/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_13Oct2017_3_1() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "11/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "16/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_09Oct2017_3_1() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 9);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "04/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "09/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_09Oct2017_5_3() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 9);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 5, 3, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "06/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "11/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Oct2017() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "31/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Feb2017() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 1, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/02/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "28/02/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_3_30() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 3, 30, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "03/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "30/04/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_29_3() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 29, 3, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "29/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "03/05/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_15_10() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 15, 10, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "15/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "10/05/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_2_11() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 2, 11, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/02/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "30/11/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_1_12() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 1, 12, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/01/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "31/12/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_9_5() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 9, 5, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/09/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "31/05/2018", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_10_5() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 10, 5, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "31/05/2018", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_11_5() throws Exception {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 11, 5, calendar.getTime());
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/11/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "31/05/2018", sdf.format(helper.getDateEnd()));
    }

}
