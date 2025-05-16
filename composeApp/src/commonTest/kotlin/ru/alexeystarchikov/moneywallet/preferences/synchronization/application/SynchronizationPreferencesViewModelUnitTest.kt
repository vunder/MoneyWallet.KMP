package ru.alexeystarchikov.moneywallet.preferences.synchronization.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDao
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SynchronizationPreferencesViewModelUnitTest {
    private lateinit var appPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var syncPrefsAccessorMock: SynchronizationPreferenceAccessor
    private lateinit var wdbMock: IWorkDatabase
    private lateinit var authWrapperMock: AuthLayerWrapper
    private lateinit var licenseServiceMock: LicenseService
    private lateinit var purchaseServiceMock: ServerLicenseService
    private lateinit var syncStatusProviderMock: SynchronizationStatusProvider

    private lateinit var sut: SynchronizationPreferencesViewModel

    @BeforeTest
    fun setup() {
        appPrefsAccessorMock = mock {
            every { extendedPreferencesFlow } returns flowOf()
        }
        syncPrefsAccessorMock = mock {
            every { authProviderFlow } returns flowOf()
            every { syncEnabledFlow } returns flowOf()
            every { autoSyncEnabledFlow } returns flowOf()
            every { autoSyncWifiOnlyFlow } returns flowOf()
            every { autoSyncPeriodFlow } returns flowOf()
            every { syncShowResultsFlow } returns flowOf()
            every { showSyncNotificationsWithResultsOnlyFlow } returns flowOf()
        }
        wdbMock = mock(MockMode.autofill) {
            every { workDao } returns mock<WorkDao> {
                every { lastTaskWork(any<String>()) } returns flowOf()
            }
        }
        authWrapperMock = mock {
            every { userId } returns ""
            every { authHeader } returns ""
            every { state } returns flowOf()
        }
        licenseServiceMock = mock {
            every { status } returns MutableSharedFlow()
            every { licenseStatus } returns MutableSharedFlow()
        }
        purchaseServiceMock = mock()
        syncStatusProviderMock = mock {
            every { workName } returns ""
            every { syncInProgress } returns flowOf()
            every { syncRunStatus } returns flowOf()
        }

        sut = SynchronizationPreferencesViewModel(
            appPrefsAccessorMock,
            syncPrefsAccessorMock,
            wdbMock,
            authWrapperMock,
            licenseServiceMock,
            syncStatusProviderMock,
            mock(),
            mock()
        )
    }

//    @Test
//    fun canGetLicense_shouldBeTrue_WhenUnknownLicenseStatus() = runTest {
//        Mockito.`when`(licenseService.status).thenReturn(flowOf(LicenseCheckState.Unknown).shareIn(
//            CoroutineScope(testDispatcher), SharingStarted.Eagerly))
//        Assertions.assertTrue(sut.canGetLicense.first())
//    }

    @Test
    fun `launchSync should check running status`() {
        every { syncStatusProviderMock.isRunning } returns true

        sut.launchSync()

        verify { syncStatusProviderMock.isRunning }
    }

    @Test
    fun `launchSync should not launch sync if already running`() {
        every { syncStatusProviderMock.isRunning } returns true

        val result = sut.launchSync()

        assertFalse(result)
        verify(VerifyMode.exactly(0)) { syncStatusProviderMock.manualLaunch(any(), any()) }
    }

    @Test
    fun `launchSync should launch sync when not running`() {
        every { syncStatusProviderMock.isRunning } returns false
        every { syncStatusProviderMock.manualLaunch(any(), any()) } returns Unit
        every { authWrapperMock.authHeader } returns "header"
        every { authWrapperMock.userId } returns "user"

        val result = sut.launchSync()

        assertTrue(result)
        verify { syncStatusProviderMock.manualLaunch("user", "header") }
    }
}
