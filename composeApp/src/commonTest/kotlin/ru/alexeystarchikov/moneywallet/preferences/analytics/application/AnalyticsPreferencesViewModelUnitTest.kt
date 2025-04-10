package ru.alexeystarchikov.moneywallet.preferences.analytics.application

import dev.mokkery.MockMode
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test

class AnalyticsPreferencesViewModelUnitTest {
    private lateinit var prefsMock: AnalyticsPreferenceAccessor
    private lateinit var sut: AnalyticsPreferencesViewModel

    @BeforeTest
    fun setup() {
        prefsMock = mock(MockMode.autofill)

        sut = AnalyticsPreferencesViewModel(prefsMock)
    }

    @Test
    fun `setCrashReports should set prefs value`() = runTest {
        listOf(true, false).forEach { value ->
            sut.setCrashReports(value).join()

            verifySuspend { prefsMock.setCrashReports(value) }
        }
    }

    @Test
    fun `setSendAnalytics should set prefs value`() = runTest {
        listOf(true, false).forEach { value ->
            sut.setSendAnalytics(value).join()

            verifySuspend { prefsMock.setSendAnalytics(value) }
        }
    }
}