package ru.alexeystarchikov.moneywallet.Reports

import android.content.SharedPreferences
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import java.text.DateFormat
import java.util.*

class ReportConfigurationUnitTest {
    private lateinit var mPreferences: SharedPreferences
    private lateinit var mConfiguration: ReportConfiguration

    @Before
    fun setup() {
        mPreferences = Mockito.mock(SharedPreferences::class.java)
        mConfiguration = ReportConfiguration(mPreferences)
    }

    @Test
    fun isAllTheTime_true() {
        Mockito.`when`(mPreferences.getInt(ArgumentMatchers.contains(ReportConfiguration.DateRangeName), ArgumentMatchers.anyInt()))
                .thenReturn(ReportDateRange.AllTheTime.ordinal)
        Assert.assertTrue("for AllTheTime should returns True", mConfiguration.isAllTheTime(ReportDateRange.AllTheTime))
    }

    @Test
    fun isAllTheTime_Months3_false() {
        Mockito.`when`(mPreferences.getInt(ArgumentMatchers.eq(ReportConfiguration.DateRangeName), ArgumentMatchers.anyInt()))
                .thenReturn(ReportDateRange.Months3.ordinal)
        Assert.assertFalse("for Months3 should returns False", mConfiguration.isAllTheTime(ReportDateRange.Months3))
    }

    @Test
    fun isAllTheTime_Custom_false() {
        Mockito.`when`(mPreferences.getInt(ArgumentMatchers.eq(ReportConfiguration.DateRangeName), ArgumentMatchers.anyInt()))
                .thenReturn(ReportDateRange.Custom.ordinal)
        Assert.assertFalse("for Custom should returns False", mConfiguration.isAllTheTime(ReportDateRange.Custom))
    }

    @Test
    fun dateRange_Custom() {
        Mockito.`when`(mPreferences.getInt(ArgumentMatchers.contains(ReportConfiguration.DateRangeName), ArgumentMatchers.anyInt()))
                .thenReturn(ReportDateRange.Custom.ordinal)
        Mockito.`when`(mPreferences.contains(ArgumentMatchers.eq(ReportConfiguration.DateRangeStartName)))
                .thenReturn(true)
        Mockito.`when`(mPreferences.getString(ArgumentMatchers.eq(ReportConfiguration.DateRangeStartName), ArgumentMatchers.anyString()))
                .thenReturn("2017-04-23T00:00:00")
        Mockito.`when`(mPreferences.contains(ArgumentMatchers.eq(ReportConfiguration.DateRangeEndName)))
                .thenReturn(true)
        Mockito.`when`(mPreferences.getString(ArgumentMatchers.eq(ReportConfiguration.DateRangeEndName), ArgumentMatchers.anyString()))
                .thenReturn("2018-02-16T23:59:59.999")
        val dates = arrayOfNulls<Date>(2)
        mConfiguration.getDateRange(dates, ReportDateRange.Months3)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar[2017, 3] = 23
        val dateFormat = DateFormat.getDateInstance(DateFormat.DEFAULT)
        Assert.assertEquals("Start date is incorrect", dateFormat.format(calendar.time), dateFormat.format(dates[0]!!))
        calendar[2018, 1] = 16
        Assert.assertEquals("End date is incorrect", dateFormat.format(calendar.time), dateFormat.format(dates[1]!!))
    }
}
