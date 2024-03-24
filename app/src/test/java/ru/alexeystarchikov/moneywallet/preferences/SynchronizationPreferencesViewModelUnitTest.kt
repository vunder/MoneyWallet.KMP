package ru.alexeystarchikov.moneywallet.preferences

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import org.junit.Before
import org.junit.Rule
import org.junit.jupiter.api.BeforeEach
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SharedDataPreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

@OptIn(ExperimentalCoroutinesApi::class)
class SynchronizationPreferencesViewModelUnitTest {
    lateinit var prefsAccessor: PreferenceAccessor
    lateinit var appPrefsAccessor: ApplicationPreferenceAccessor
    lateinit var sharedDataPrefsAccessor: SharedDataPreferenceAccessor
    lateinit var wdb: WorkDatabase
    lateinit var authWrapper: AuthLayerWrapper
    lateinit var licenseService: LicenseService
    lateinit var purchaseService: PurchaseService
    lateinit var sut: SynchronizationPreferencesViewModel

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun oneTimeSetup() {
        Dispatchers.setMain(testDispatcher)
    }

    @BeforeEach
    fun setup() {
        prefsAccessor = Mockito.mock(PreferenceAccessor::class.java)
        appPrefsAccessor = Mockito.mock(ApplicationPreferenceAccessor::class.java)
        sharedDataPrefsAccessor = Mockito.mock(SharedDataPreferenceAccessor::class.java)
        wdb = Mockito.mock(WorkDatabase::class.java)
        authWrapper = Mockito.mock(AuthLayerWrapper::class.java)
        licenseService = Mockito.mock(LicenseService::class.java)
        purchaseService = Mockito.mock(PurchaseService::class.java)

        sut = SynchronizationPreferencesViewModel(
            prefsAccessor,
            appPrefsAccessor,
            wdb,
            authWrapper,
            licenseService,
            sharedDataPrefsAccessor,
            purchaseService
        )
    }

//    @Test
//    fun canGetLicense_shouldBeTrue_WhenUnknownLicenseStatus() = runTest {
//        Mockito.`when`(licenseService.status).thenReturn(flowOf(LicenseCheckState.Unknown).shareIn(
//            CoroutineScope(testDispatcher), SharingStarted.Eagerly))
//        Assertions.assertTrue(sut.canGetLicense.first())
//    }
}
