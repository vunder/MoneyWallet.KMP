package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;

public class ReportConfigurationUnitTest {

    private SharedPreferences mPreferences;
    private ReportConfiguration mConfiguration;

    @Before
    public void Setup() {
        mPreferences = Mockito.mock(SharedPreferences.class);
        mConfiguration = new ReportConfiguration(mPreferences);
    }

    @Test
    public void isAllTheTime_true() {
        Mockito.when(mPreferences.getInt(ArgumentMatchers.contains(ReportConfiguration.DateRangeName), anyInt()))
                .thenReturn(ReportDateRange.AllTheTime.ordinal());
        assertTrue("for AllTheTime should returns True", mConfiguration.isAllTheTime(ReportDateRange.AllTheTime));
    }

    @Test
    public void isAllTheTime_Months3_false() {
        Mockito.when(mPreferences.getInt(ArgumentMatchers.eq(ReportConfiguration.DateRangeName), anyInt()))
                .thenReturn(ReportDateRange.Months3.ordinal());
        assertFalse("for Months3 should returns False", mConfiguration.isAllTheTime(ReportDateRange.Months3));
    }

    @Test
    public void isAllTheTime_Custom_false() {
        Mockito.when(mPreferences.getInt(ArgumentMatchers.eq(ReportConfiguration.DateRangeName), anyInt()))
                .thenReturn(ReportDateRange.Custom.ordinal());
        assertFalse("for Custom should returns False", mConfiguration.isAllTheTime(ReportDateRange.Custom));
    }

    @Test
    public void getDateRange_Custom() {
        Mockito.when(mPreferences.getInt(ArgumentMatchers.contains(ReportConfiguration.DateRangeName), anyInt()))
                .thenReturn(ReportDateRange.Custom.ordinal());
        Mockito.when(mPreferences.contains(ArgumentMatchers.eq(ReportConfiguration.DateRangeStartName)))
                .thenReturn(true);
        Mockito.when(mPreferences.getString(ArgumentMatchers.eq(ReportConfiguration.DateRangeStartName), anyString()))
                .thenReturn("2017-04-23T00:00:00");
        Mockito.when(mPreferences.contains(ArgumentMatchers.eq(ReportConfiguration.DateRangeEndName)))
                .thenReturn(true);
        Mockito.when(mPreferences.getString(ArgumentMatchers.eq(ReportConfiguration.DateRangeEndName), anyString()))
                .thenReturn("2018-02-16T23:59:59.999");
        Date[] dates = new Date[2];
        mConfiguration.getDateRange(dates, ReportDateRange.Months3);
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.set(2017, 3, 23);
        DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT);
        assertEquals("Start date is incorrect", dateFormat.format(calendar.getTime()), dateFormat.format(dates[0]));
        calendar.set(2018, 1, 16);
        assertEquals("End date is incorrect", dateFormat.format(calendar.getTime()), dateFormat.format(dates[1]));
    }

}
