package ru.alexeystarchikov.moneywallet.Reports

import android.content.SharedPreferences
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange

class ReportConfigurationGetDateRangeUnitTest {
    private lateinit var mPreferences: SharedPreferences
    private lateinit var mConfiguration: ReportConfiguration

    @Before
    fun setup() {
        mPreferences = Mockito.mock(SharedPreferences::class.java)
        mConfiguration = ReportConfiguration(mPreferences)
    }

    @Test
    fun dateRange() {
        val data = hashMapOf(
                0 to ReportDateRange.Months1,
                1 to ReportDateRange.PrevMonth,
                2 to ReportDateRange.Months3,
                3 to ReportDateRange.HalfYear,
                4 to ReportDateRange.Year,
                5 to ReportDateRange.Custom,
                6 to ReportDateRange.AllTheTime
        )
        data.forEach {
            val mInput = it.key
            val mExpected = it.value
            Mockito.`when`(mPreferences.getInt(ArgumentMatchers.contains(ReportConfiguration.DateRangeName), ArgumentMatchers.anyInt()))
                    .thenReturn(mInput)
            Assert.assertEquals(String.format("for %s should be %s", mInput.toString(), mExpected.toString()),
                    mExpected,
                    mConfiguration.getDateRange(mExpected))
        }
    }
}
