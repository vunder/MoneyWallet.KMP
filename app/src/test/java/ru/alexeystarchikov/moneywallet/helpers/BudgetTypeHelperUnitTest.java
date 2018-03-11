package ru.alexeystarchikov.moneywallet.helpers;

import org.junit.Before;
import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.BudgetType;

import static org.junit.Assert.assertEquals;

public class BudgetTypeHelperUnitTest {

    private Locale mLocale;

    @Before
    public void setup() {
        mLocale = new Locale("ru", "ru");
    }

    @Test
    public void rangeWeeklyBudget() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2018, 2, 11);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "05/03/2018", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "12/03/2018", sdf.format(helper.getDateEnd()));
        assertEquals("Wrong budget end date", "11/03/2018", sdf.format(helper.getBudgetDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_13Oct2017_1_6() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 1, 6, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "09/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "15/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_13Oct2017_1_4() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 1, 4, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "09/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "13/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_13Oct2017_4_1() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 4, 1, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "12/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "17/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_13Oct2017_3_1() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "11/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "17/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_09Oct2017_3_1() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 9);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 3, 1, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "04/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "10/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeeklyRangeForDate_09Oct2017_5_3() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 9);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 5, 3, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "06/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "12/10/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Oct2017() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/11/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Feb2017() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 1, 13);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/02/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/03/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_3_30() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 3, 30, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "03/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/05/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_29_3() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 29, 3, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "29/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "03/05/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateMonthlyRangeForDate_Apr2016_15_10() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2016, 3, 20);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Monthly, 15, 10, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "15/04/2016", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "10/05/2016", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_2_11() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 2, 11, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/02/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/12/2017", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_1_12() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 1, 12, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/01/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/01/2018", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_9_5() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 9, 5, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/09/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/06/2018", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_10_5() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 10, 5, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/10/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/06/2018", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateYearlyRangeForDate_14Oct2017_11_5() throws Exception {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 9, 14);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Yearly, 11, 5, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date", "01/11/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date", "01/06/2018", sdf.format(helper.getDateEnd()));
    }

    @Test
    public void dateWeekly() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.set(2015, 6, 31);
        BudgetTypeHelper helper = new BudgetTypeHelper(BudgetType.Weekly, 1, 7, calendar.getTime(), mLocale);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        assertEquals("Wrong start date 31.07.2015, 1-7", "27/07/2015", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date 31.07.2015, 1-7", "03/08/2015", sdf.format(helper.getDateEnd()));

        helper = new BudgetTypeHelper(BudgetType.Weekly, 2, 6, calendar.getTime(), mLocale);
        assertEquals("Wrong start date 31.07.2015, 2-6", "28/07/2015", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date 31.07.2015, 2-6", "02/08/2015", sdf.format(helper.getDateEnd()));

        helper = new BudgetTypeHelper(BudgetType.Weekly, -10, 17, calendar.getTime(), mLocale);
        assertEquals("Wrong start date 31.07.2015, (-10)-17", "27/07/2015", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date 31.07.2015, (-10)-17", "03/08/2015", sdf.format(helper.getDateEnd()));

        helper = new BudgetTypeHelper(BudgetType.Weekly, 1, 17, calendar.getTime(), mLocale);
        assertEquals("Wrong start date 31.07.2015, 1-17", "27/07/2015", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date 31.07.2015, 1-17", "03/08/2015", sdf.format(helper.getDateEnd()));

        calendar = Calendar.getInstance(mLocale);
        calendar.set(2017, 3, 9);
        helper = new BudgetTypeHelper(BudgetType.Weekly, 1, 6, calendar.getTime(), mLocale);
        assertEquals("Wrong start date 09.04.2017, 0-6", "03/04/2017", sdf.format(helper.getDateStart()));
        assertEquals("Wrong end date 09.04.2017, 0-6", "09/04/2017", sdf.format(helper.getDateEnd()));
    }

}
