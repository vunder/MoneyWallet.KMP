package ru.alexeystarchikov.moneywallet.preferences

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Before
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.preferences.application.SynchronizationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService

@OptIn(ExperimentalCoroutinesApi::class)
class SynchronizationPreferencesViewModelUnitTest {
    lateinit var prefsAccessor: PreferenceAccessor
    lateinit var wdb: WorkDatabase
    lateinit var authWrapper: AuthLayerWrapper
    lateinit var licenseService: LicenseService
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
        wdb = Mockito.mock(WorkDatabase::class.java)
        authWrapper = Mockito.mock(AuthLayerWrapper::class.java)
        licenseService = Mockito.mock(LicenseService::class.java)

        sut = SynchronizationPreferencesViewModel(prefsAccessor, wdb, authWrapper, licenseService)
    }

//    @Test
//    fun canGetLicense_shouldBeTrue_WhenUnknownLicenseStatus() = runTest {
//        Mockito.`when`(licenseService.status).thenReturn(flowOf(LicenseCheckState.Unknown).shareIn(
//            CoroutineScope(testDispatcher), SharingStarted.Eagerly))
//        Assertions.assertTrue(sut.canGetLicense.first())
//    }
}
