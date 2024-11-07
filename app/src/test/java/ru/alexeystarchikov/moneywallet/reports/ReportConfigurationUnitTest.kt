package ru.alexeystarchikov.moneywallet.reports

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Assumptions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange

class ReportConfigurationUnitTest {
    private lateinit var mPreferences: SharedPreferences
    private lateinit var mConfiguration: ReportConfiguration
    private val sdf = LocalDateTime.Format {
        dayOfMonth()
        char('/')
        monthNumber()
        char('/')
        year()
    }

    @BeforeEach
    fun setup() {
        mPreferences = mockk<SharedPreferences> {
            every { registerOnSharedPreferenceChangeListener(any()) } returns Unit
        }
        mConfiguration = ReportConfiguration(mPreferences)
    }

    @Test
    fun isAllTheTime_true() {
        every {
            mPreferences.getInt(
                ReportConfiguration.DateRangeName,
                any<Int>()
            )
        } returns ReportDateRange.AllTheTime.ordinal

        Assumptions.assumeTrue(
            mConfiguration.isAllTheTime(ReportDateRange.AllTheTime),
            "for AllTheTime should returns True"
        )
    }

    @Test
    fun isAllTheTime_Months3_false() {
        every {
            mPreferences.getInt(
                ReportConfiguration.DateRangeName,
                any<Int>()
            )
        } returns ReportDateRange.Months3.ordinal

        Assumptions.assumeFalse(
            mConfiguration.isAllTheTime(ReportDateRange.Months3),
            "for Months3 should returns False"
        )
    }

    @Test
    fun isAllTheTime_Custom_false() {
        every {
            mPreferences.getInt(
                ReportConfiguration.DateRangeName,
                any<Int>()
            )
        } returns ReportDateRange.Custom.ordinal
        every { mPreferences.contains(ReportConfiguration.DateRangeStartName) } returns false
        every { mPreferences.contains(ReportConfiguration.DateRangeEndName) } returns false

        Assumptions.assumeFalse(
            mConfiguration.isAllTheTime(ReportDateRange.Custom),
            "for Custom should returns False"
        )
    }

    @Test
    fun dateRange_Custom() {
        every {
            mPreferences.getInt(
                ReportConfiguration.DateRangeName,
                any<Int>()
            )
        } returns ReportDateRange.Custom.ordinal

        every { mPreferences.contains(ReportConfiguration.DateRangeStartName) } returns true
        every {
            mPreferences.getString(ReportConfiguration.DateRangeStartName, any<String>())
        } returns "2017-04-23T00:00:00"
        every { mPreferences.contains(ReportConfiguration.DateRangeEndName) } returns true
        every {
            mPreferences.getString(ReportConfiguration.DateRangeEndName, any<String>())
        } returns "2018-02-16T23:59:59.999"
        val dates = Array(2) { currentLocalDateTime() }
        mConfiguration.getDateRange(dates, ReportDateRange.Months3)
        var calendar = LocalDateTime(2017, 4, 23, 0, 0)
        val dateFormat = LocalDateTime.Formats.ISO
        Assertions.assertEquals(
            dateFormat.format(calendar),
            dateFormat.format(dates[0]),
            "Start date is incorrect"
        )
        calendar = LocalDateTime(2018, 2, 16, 23, 59, 59, 999_000_000)
        Assertions.assertEquals(
            dateFormat.format(calendar),
            dateFormat.format(dates[1]),
            "End date is incorrect"
        )
    }
}
