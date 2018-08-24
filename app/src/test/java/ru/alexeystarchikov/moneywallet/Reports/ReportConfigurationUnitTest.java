package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;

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
        assertTrue("for AllTheTime should returns True", mConfiguration.isAllTheTime());
    }

    @Test
    public void isAllTheTime_Months3_false() {
        Mockito.when(mPreferences.getInt(ArgumentMatchers.eq(ReportConfiguration.DateRangeName), anyInt()))
                .thenReturn(ReportDateRange.Months3.ordinal());
        assertFalse("for Months3 should returns False", mConfiguration.isAllTheTime());
    }

    @Test
    public void isAllTheTime_Custom_false() {
        Mockito.when(mPreferences.getInt(ArgumentMatchers.eq(ReportConfiguration.DateRangeName), anyInt()))
                .thenReturn(ReportDateRange.Custom.ordinal());
        assertFalse("for Custom should returns False", mConfiguration.isAllTheTime());
    }

}
