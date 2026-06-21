package ru.alexeystarchikov.moneywallet.main_screen.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelUnitTest {
    private lateinit var appPrefsAccessor: ApplicationPreferenceAccessor
    private lateinit var syncPrefsAccessor: SynchronizationPreferenceAccessor
    private lateinit var authWrapper: AuthLayerWrapper
    private lateinit var appAnalytics: AppAnalytics
    private lateinit var syncStatusProvider: SynchronizationStatusProvider
    private lateinit var appRateStorage: AppRateStorage
    private lateinit var appRate: AppRate

    private lateinit var sut: MainViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        appPrefsAccessor = mock {
            every { isRussian } returns false
        }
        syncPrefsAccessor = mock {
            every { syncEnabledFlow } returns flowOf(false)
        }
        authWrapper = mock {
            every { state } returns flowOf()
            everySuspend { initialize() } returns true
            every { userId } returns ""
            every { authHeader } returns ""
        }
        appAnalytics = mock {
            everySuspend { trackScreen(any()) } returns Unit
        }
        syncStatusProvider = mock {
            every { syncInProgress } returns flowOf(false)
            every { isRunning } returns false
            everySuspend { manualLaunch(any(), any()) } returns Unit
        }
        appRateStorage = mock {
            every { changesFlow } returns flowOf(Unit)
        }
        appRate = mock {
            everySuspend { shouldShowRateDialog() } returns false
        }

        sut = MainViewModel(
            appPrefsAccessor,
            syncPrefsAccessor,
            authWrapper,
            appAnalytics,
            syncStatusProvider,
            appRateStorage,
            appRate
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `trackScreen should call analytics`() {
        sut.trackScreen("TestScreen")

        verifySuspend { appAnalytics.trackScreen("TestScreen") }
    }

    @Test
    fun `launchSync should initialize auth and call manual launch`() = runTest {
        every { syncStatusProvider.isRunning } returns false

        sut.launchSync({}).join()

        verifySuspend { authWrapper.initialize() }
        verifySuspend { syncStatusProvider.manualLaunch(any(), any()) }
    }

    @Test
    fun `launchSync should call onAlreadyRunning when sync is already running`() = runTest {
        every { syncStatusProvider.isRunning } returns true
        var onAlreadyRunningCalled = false

        sut.launchSync { onAlreadyRunningCalled = true }.join()

        assertTrue(onAlreadyRunningCalled)
    }

    @Test
    fun `syncEnabled should return false by default`() = runTest {
        syncPrefsAccessor = mock {
            every { syncEnabledFlow } returns flowOf(false)
        }
        sut = MainViewModel(
            appPrefsAccessor,
            syncPrefsAccessor,
            authWrapper,
            appAnalytics,
            syncStatusProvider,
            appRateStorage,
            appRate
        )

        assertFalse(sut.syncEnabled.value)
    }

    @Test
    fun `isRussian should reflect preference`() {
        appPrefsAccessor = mock {
            every { isRussian } returns true
        }
        sut = MainViewModel(
            appPrefsAccessor,
            syncPrefsAccessor,
            authWrapper,
            appAnalytics,
            syncStatusProvider,
            appRateStorage,
            appRate
        )

        assertTrue(sut.isRussian)
    }
}
