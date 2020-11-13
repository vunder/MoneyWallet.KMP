package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import java.util.Arrays;
import java.util.Collection;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;

import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange;

@RunWith(Parameterized.class)
public class ReportConfigurationGetDateRangeUnitTest {

    @Parameterized.Parameters
    public static Collection<Object[]> data() {
        return Arrays.asList(new Object[][] {
                {0, ReportDateRange.Months1},
                {1, ReportDateRange.PrevMonth},
                {2, ReportDateRange.Months3},
                {3, ReportDateRange.HalfYear},
                {4, ReportDateRange.Year},
                {5, ReportDateRange.Custom},
                {6, ReportDateRange.AllTheTime}
        });
    }

    private int mInput;
    private ReportDateRange mExpected;
    private SharedPreferences mPreferences;
    private ReportConfiguration mConfiguration;

    public ReportConfigurationGetDateRangeUnitTest(int input, ReportDateRange expected) {
        mInput = input;
        mExpected = expected;
    }

    @Before
    public void Setup() {
        mPreferences = Mockito.mock(SharedPreferences.class);
        mConfiguration = new ReportConfiguration(mPreferences);
    }

    @Test
    public void getDateRange() {
        Mockito.when(mPreferences.getInt(ArgumentMatchers.contains(ReportConfiguration.DateRangeName), anyInt()))
                .thenReturn(mInput);
        assertEquals(
                String.format("for %s should be %s", String.valueOf(mInput), mExpected.toString()),
                mExpected,
                mConfiguration.getDateRange(mExpected));
    }

}
