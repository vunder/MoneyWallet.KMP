package ru.alexeystarchikov.moneywallet.preferences

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.BeforeEach
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SynchronizationWorkerConfigurator
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

@OptIn(ExperimentalCoroutinesApi::class)
class SynchronizationPreferencesViewModelUnitTest {
    lateinit var prefsAccessor: PreferenceAccessor
    lateinit var appPrefsAccessor: ApplicationPreferenceAccessor
    lateinit var syncPrefsAccessor: SynchronizationPreferenceAccessor
    lateinit var wdb: WorkDatabase
    lateinit var authWrapper: AuthLayerWrapper
    lateinit var licenseService: LicenseService
    lateinit var purchaseService: PurchaseService
    lateinit var sut: SynchronizationPreferencesViewModel

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun oneTimeSetup() {
        Dispatchers.setMain(testDispatcher)
    }

    @BeforeEach
    fun setup() {
        prefsAccessor = mockk<PreferenceAccessor>()
        appPrefsAccessor = mockk<ApplicationPreferenceAccessor>()
        syncPrefsAccessor = mockk<SynchronizationPreferenceAccessor>()
        wdb = mockk<WorkDatabase>()
        authWrapper = mockk<AuthLayerWrapper>()
        licenseService = mockk<LicenseService>()
        purchaseService = mockk<PurchaseService>()

        sut = SynchronizationPreferencesViewModel(
            prefsAccessor,
            appPrefsAccessor,
            syncPrefsAccessor,
            wdb,
            authWrapper,
            licenseService,
            purchaseService,
            mockk<SynchronizationWorkerConfigurator>()
        )
    }

//    @Test
//    fun canGetLicense_shouldBeTrue_WhenUnknownLicenseStatus() = runTest {
//        Mockito.`when`(licenseService.status).thenReturn(flowOf(LicenseCheckState.Unknown).shareIn(
//            CoroutineScope(testDispatcher), SharingStarted.Eagerly))
//        Assertions.assertTrue(sut.canGetLicense.first())
//    }
}
