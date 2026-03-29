package ru.alexeystarchikov.moneywallet.reports

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ReportConfigurationImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var preferencesMock: MutablePreferences
    private lateinit var crashLoggerMock: CrashLogger
    private lateinit var sut: ReportConfigurationImpl

    @BeforeTest
    fun setup() = runTest {
        val dataStore = dataStoreFactoryMock.create("foo")
        preferencesMock = dataStore.data.first().toMutablePreferences()
        crashLoggerMock = mock {
            every { logError(any<Throwable>(), any(), any()) } returns Unit
        }

        sut = ReportConfigurationImpl(preferencesMock, crashLoggerMock)
    }

    @Test
    fun isAllTheTime_true() {
        preferencesMock[intPreferencesKey(ReportConfiguration.DateRangeName)] =
            ReportDateRange.AllTheTime.ordinal

        assertTrue(
            sut.isAllTheTime(ReportDateRange.AllTheTime),
            "for AllTheTime should returns True"
        )
    }

    @Test
    fun isAllTheTime_Months3_false() {
        preferencesMock[intPreferencesKey(ReportConfiguration.DateRangeName)] =
            ReportDateRange.Months3.ordinal

        assertFalse(
            sut.isAllTheTime(ReportDateRange.Months3),
            "for Months3 should returns False"
        )
    }

    @Test
    fun isAllTheTime_Custom_false() {
        preferencesMock[intPreferencesKey(ReportConfiguration.DateRangeName)] =
            ReportDateRange.Custom.ordinal

        assertFalse(
            sut.isAllTheTime(ReportDateRange.Custom),
            "for Custom should returns False"
        )
    }

    @Test
    fun dateRange_Custom() {
        preferencesMock[intPreferencesKey(ReportConfiguration.DateRangeName)] =
            ReportDateRange.Custom.ordinal

        preferencesMock[stringPreferencesKey(ReportConfiguration.DateRangeStartName)] =
            "2017-04-23T00:00:00"
        preferencesMock[stringPreferencesKey(ReportConfiguration.DateRangeEndName)] =
            "2018-02-16T23:59:59.999"

        val dates = Array(2) { currentLocalDateTime() }
        sut.getDateRange(dates, ReportDateRange.Months3)

        var calendar = LocalDateTime(2017, 4, 23, 0, 0)
        val dateFormat = LocalDateTime.Formats.ISO
        assertEquals(
            dateFormat.format(calendar),
            dateFormat.format(dates[0]),
            "Start date is incorrect"
        )
        calendar = LocalDateTime(2018, 2, 16, 23, 59, 59, 999_000_000)
        assertEquals(
            dateFormat.format(calendar),
            dateFormat.format(dates[1]),
            "End date is incorrect"
        )
    }

    @Test
    fun getDateRange() {
        hashMapOf(
            0 to ReportDateRange.Months1,
            1 to ReportDateRange.PrevMonth,
            2 to ReportDateRange.Months3,
            3 to ReportDateRange.HalfYear,
            4 to ReportDateRange.Year,
            5 to ReportDateRange.Custom,
            6 to ReportDateRange.AllTheTime
        ).forEach { (input, expected) ->
            preferencesMock[intPreferencesKey(ReportConfiguration.DateRangeName)] = input

            val result = sut.getDateRange(expected)

            assertEquals(expected, result, "for $input should be $expected")
        }
    }

    @Test
    fun `receivers should return null when there is no stored property`() {
        assertNull(sut.receivers)
    }

    @Test
    fun `receivers should return empty when property stores empty`() {
        preferencesMock[stringSetPreferencesKey(ReportConfiguration.ReceiversName)] = emptySet()

        val result = sut.receivers

        assertNotNull(result)
        assertEquals(0, result.size)
    }

    @Test
    fun `receivers should not include invalid Uuid`() {
        preferencesMock[stringSetPreferencesKey(ReportConfiguration.ReceiversName)] =
            setOf(Uuid.random().asString(), "123", Uuid.random().asString())

        val result = sut.receivers

        assertNotNull(result)
        assertEquals(2, result.size)
    }
}
