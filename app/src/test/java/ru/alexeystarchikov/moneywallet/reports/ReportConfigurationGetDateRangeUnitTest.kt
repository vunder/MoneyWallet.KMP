package ru.alexeystarchikov.moneywallet.reports

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange

class ReportConfigurationGetDateRangeUnitTest {
    private lateinit var mPreferences: SharedPreferences
    private lateinit var mConfiguration: ReportConfiguration

    @BeforeEach
    fun setup() {
        mPreferences = mockk<SharedPreferences> {
            every { registerOnSharedPreferenceChangeListener(any()) } returns Unit
        }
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
            every {
                mPreferences.getInt(ReportConfiguration.DateRangeName, any<Int>())
            } returns mInput
            every { mPreferences.contains(ReportConfiguration.DateRangeStartName) } returns false
            every { mPreferences.contains(ReportConfiguration.DateRangeEndName) } returns false

            Assertions.assertEquals(
                mExpected,
                mConfiguration.getDateRange(mExpected),
                String.format("for %s should be %s", mInput.toString(), mExpected.toString())
            )
        }
    }
}
