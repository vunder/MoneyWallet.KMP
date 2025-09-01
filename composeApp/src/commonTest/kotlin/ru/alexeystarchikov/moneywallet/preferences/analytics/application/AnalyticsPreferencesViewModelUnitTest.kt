package ru.alexeystarchikov.moneywallet.preferences.analytics.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import kotlin.test.BeforeTest
import kotlin.test.Test

class AnalyticsPreferencesViewModelUnitTest {
    private lateinit var prefsMock: AnalyticsPreferenceAccessor
    private lateinit var permissionsControllerMock: PermissionsController
    private lateinit var sut: AnalyticsPreferencesViewModel

    @BeforeTest
    fun setup() {
        prefsMock = mock(MockMode.autofill)
        permissionsControllerMock = mock()

        sut = AnalyticsPreferencesViewModel(prefsMock, permissionsControllerMock)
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

    @Test
    fun `hasAnalyticsPermissions should call hasAnalyticsPermission`() {
        every { permissionsControllerMock.hasAnalyticsPermission() } returns true
        sut.hasAnalyticsPermissions()
        verify {
            permissionsControllerMock.hasAnalyticsPermission()
        }
    }

    @Test
    fun `requestPermissions should call requestAnalyticsPermission`() {
        every { permissionsControllerMock.requestAnalyticsPermission() } returns Unit
        sut.requestPermissions()
        verify {
            permissionsControllerMock.requestAnalyticsPermission()
        }
    }
}