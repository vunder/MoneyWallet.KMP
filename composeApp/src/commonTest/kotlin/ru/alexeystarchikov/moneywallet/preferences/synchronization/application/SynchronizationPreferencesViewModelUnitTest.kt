package ru.alexeystarchikov.moneywallet.preferences.synchronization.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import com.mimetis.dotmim.sync.DataRowState
import com.mimetis.dotmim.sync.SyncResult
import com.mimetis.dotmim.sync.messages.DatabaseChangesApplied
import com.mimetis.dotmim.sync.messages.TableChangesApplied
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDao
import ru.alexeystarchikov.moneywallet.dao.worklog.WorklogDao
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncLicenseStatus
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncStatus
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseStore
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class SynchronizationPreferencesViewModelUnitTest {
    private lateinit var appPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var syncPrefsAccessorMock: SynchronizationPreferenceAccessor
    private lateinit var wdbMock: IWorkDatabase
    private lateinit var authWrapperMock: AuthLayerWrapper
    private lateinit var licenseServiceMock: LicenseService
    private lateinit var workDaoMock: WorkDao
    private lateinit var worklogDaoMock: WorklogDao
    private lateinit var appServicesMock: AppServices
    private lateinit var platformMock: Platform
    private lateinit var syncStatusProviderMock: SynchronizationStatusProvider

    private lateinit var sut: SynchronizationPreferencesViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        appPrefsAccessorMock = mock {
            every { extendedPreferencesFlow } returns flowOf()
        }
        syncPrefsAccessorMock = mock(MockMode.autofill) {
            every { authProviderFlow } returns flowOf()
            every { syncEnabledFlow } returns flowOf()
            every { autoSyncEnabledFlow } returns flowOf()
            every { autoSyncWifiOnlyFlow } returns flowOf()
            every { autoSyncPeriodFlow } returns flowOf()
            every { syncShowResultsFlow } returns flowOf()
            every { showSyncNotificationsWithResultsOnlyFlow } returns flowOf()
        }
        workDaoMock = mock {
            every { lastTaskWork(any<String>()) } returns flowOf()
        }
        worklogDaoMock = mock()
        wdbMock = mock {
            every { workDao } returns workDaoMock
            every { worklogDao } returns worklogDaoMock
        }
        authWrapperMock = mock(MockMode.autofill) {
            every { userId } returns ""
            every { authHeader } returns ""
            every { state } returns flowOf()
        }
        licenseServiceMock = mock(MockMode.autofill) {
            every { status } returns MutableSharedFlow()
            every { licenseStatus } returns MutableSharedFlow()
        }
        appServicesMock = mock(MockMode.autofill)
        platformMock = mock(MockMode.autofill)
        syncStatusProviderMock = mock(MockMode.autofill) {
            every { workName } returns ""
            every { syncInProgress } returns flowOf()
            every { syncRunStatus } returns flowOf()
        }

        createSut()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The view model takes its flows when created: call again after stubbing another flow. */
    private fun createSut() {
        sut = SynchronizationPreferencesViewModel(
            appPrefsAccessorMock,
            syncPrefsAccessorMock,
            wdbMock,
            authWrapperMock,
            licenseServiceMock,
            syncStatusProviderMock,
            appServicesMock,
            platformMock
        )
    }

    @Test
    fun `canGetLicense should be true unless a check is running`() = runTest {
        LicenseCheckState.entries.forEach { state ->
            every { licenseServiceMock.status } returns MutableStateFlow(state)
            createSut()

            val expected = state == LicenseCheckState.Unknown || state == LicenseCheckState.Done
            assertEquals(expected, sut.canGetLicense.first(), "$state")
        }
    }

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
        verify(VerifyMode.not) { syncStatusProviderMock.manualLaunch(any(), any()) }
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

    private suspend fun latestStatus(work: Work, vararg logs: Worklog): SyncStatus {
        every { syncStatusProviderMock.workName } returns "sync"
        every { workDaoMock.lastTaskWork("sync") } returns flowOf(null, work)
        every { worklogDaoMock.get(work.id) } returns flowOf(logs.toList())
        createSut()
        return sut.latestStatusFlow.first()
    }

    private fun changes(vararg applied: Int) = DatabaseChangesApplied(
        applied.map {
            TableChangesApplied("Account", state = DataRowState.Modified, resolvedConflicts = 0, applied = it, failed = 0)
        }.toMutableList()
    )

    @Test
    fun `latestStatusFlow should sum up changes applied on both sides`() = runTest {
        val work = Work(id = Uuid.random(), startDate = LocalDateTime(2024, 3, 5, 14, 7), status = Status.Success)
        val result = SyncResult(Uuid.random(), startTime = 0, completeTime = 1000).apply {
            changesAppliedOnClient = changes(1, 2)
            changesAppliedOnServer = changes(4)
        }

        val status = latestStatus(
            work,
            Worklog(name = "SyncResult.start", value = "ignored"),
            Worklog(name = "SyncResult.finish", value = Json.encodeToString(result))
        )

        assertEquals(SyncStatus(work.startDate, Status.Success, 7, result.toString()), status)
    }

    @Test
    fun `latestStatusFlow should count no changes when the result has none`() = runTest {
        val result = SyncResult(Uuid.random(), startTime = 0, completeTime = 0)

        val status = latestStatus(
            Work(id = Uuid.random()),
            Worklog(name = "SyncResult.finish", value = Json.encodeToString(result))
        )

        assertEquals(0, status.totalChanges)
    }

    @Test
    fun `latestStatusFlow should have empty summary without a sync result`() = runTest {
        val work = Work(id = Uuid.random(), status = Status.Failure)
        val expected = SyncStatus(work.startDate, Status.Failure, 0, "")

        assertEquals(expected, latestStatus(work))
        assertEquals(expected, latestStatus(work, Worklog(name = "SyncResult.finish", value = "")))
    }

    @Test
    fun `setters should set preference values`() = runTest {
        sut.setAuthProvider(SyncAuthProvider.Yandex).join()
        sut.setSyncEnabled(true).join()
        sut.setAutoSyncEnabled(true).join()
        sut.setAutoSyncPeriod(SyncPeriod.FourHours).join()
        sut.setAutoSyncWifiOnly(true).join()
        sut.setShowResults(false).join()
        sut.setShowSyncNotificationsWithResultsOnly(true).join()
        sut.triggerEverShowerDataProcessing().join()

        verifySuspend {
            syncPrefsAccessorMock.setAuthProvider(SyncAuthProvider.Yandex)
            syncPrefsAccessorMock.setSyncEnabled(true)
            syncPrefsAccessorMock.setAutoSyncEnabled(true)
            syncPrefsAccessorMock.setAutoSyncPeriod(SyncPeriod.FourHours)
            syncPrefsAccessorMock.setAutoSyncWifiOnly(true)
            syncPrefsAccessorMock.setSyncShowResults(false)
            syncPrefsAccessorMock.setShowSyncNotificationsWithResultsOnly(true)
            syncPrefsAccessorMock.setEverShowedDataProcessing(true)
        }
    }

    @Test
    fun `state flows should expose stored values`() = runTest {
        every { syncPrefsAccessorMock.authProviderFlow } returns flowOf(SyncAuthProvider.Apple)
        stubAutoSync(enabled = true, autoSync = true, SyncPeriod.FourHours, wifiOnly = true)
        every { syncPrefsAccessorMock.syncShowResultsFlow } returns flowOf(false)
        every { syncPrefsAccessorMock.showSyncNotificationsWithResultsOnlyFlow } returns flowOf(true)
        every { syncPrefsAccessorMock.everShowedDataProcessing } returns flowOf(true)
        every { appPrefsAccessorMock.extendedPreferencesFlow } returns flowOf(true)
        createSut()

        // Waits for the stored value, which differs from the initial one
        sut.authProvider.first { it == SyncAuthProvider.Apple }
        sut.syncEnabled.first { it }
        sut.autoSyncEnabled.first { it }
        sut.autoSyncPeriod.first { it == SyncPeriod.FourHours }
        sut.autoSyncWifiOnly.first { it }
        sut.showResults.first { !it }
        sut.showSyncNotificationsWithResultsOnly.first { it }
        sut.extendedPreferences.first { it }
        assertTrue(sut.showShowDataProcessingDialog())
    }

    private fun stubAutoSync(enabled: Boolean, autoSync: Boolean, period: SyncPeriod, wifiOnly: Boolean) {
        every { syncPrefsAccessorMock.syncEnabledFlow } returns flowOf(enabled)
        every { syncPrefsAccessorMock.autoSyncEnabledFlow } returns flowOf(autoSync)
        every { syncPrefsAccessorMock.autoSyncPeriodFlow } returns flowOf(period)
        every { syncPrefsAccessorMock.autoSyncWifiOnlyFlow } returns flowOf(wifiOnly)
    }

    @Test
    fun `periodical sync should be scheduled when sync and auto sync are enabled`() {
        stubAutoSync(enabled = true, autoSync = true, SyncPeriod.HalfHour, wifiOnly = true)

        createSut()

        verify { syncStatusProviderMock.runPeriodically(0.5, true) }
        verify(VerifyMode.not) { syncStatusProviderMock.cancelPeriodical() }
    }

    @Test
    fun `periodical sync should be cancelled when sync or auto sync is disabled`() {
        listOf(true to false, false to true).forEach { (enabled, autoSync) ->
            stubAutoSync(enabled, autoSync, SyncPeriod.Hour, wifiOnly = false)
            createSut()
        }

        verify(VerifyMode.exactly(2)) { syncStatusProviderMock.cancelPeriodical() }
        verify(VerifyMode.not) { syncStatusProviderMock.runPeriodically(any(), any()) }
    }

    @Test
    fun `signing in flows should follow the auth state`() = runTest {
        every { authWrapperMock.state } returns
                flowOf(AuthState.None, AuthState.GettingApp, AuthState.GettingTokenSilently, AuthState.SignedIn)
        createSut()

        assertEquals(listOf(false, true, true, false), sut.signingInFlow.toList())
        assertEquals(listOf(false, false, false, true), sut.signedInFlow.toList())
    }

    @Test
    fun `authHeader and userId should come from the auth wrapper`() {
        every { authWrapperMock.authHeader } returns "header"
        every { authWrapperMock.userId } returns "user"

        assertEquals("header", sut.authHeader)
        assertEquals("user", sut.userId)
    }

    @Test
    fun `signIn should allow interactive flow`() = runTest {
        sut.signIn().join()

        verifySuspend { authWrapperMock.initialize(true) }
    }

    @Test
    fun `signOut should forget the license`() = runTest {
        every { authWrapperMock.signOut() } returns flowOf(true)

        sut.signOut().join()

        verifySuspend {
            licenseServiceMock.resetSavedLicense()
            authWrapperMock.signOut()
        }
    }

    @Test
    fun `license should be refreshed and reset by the service`() = runTest {
        sut.refreshLicenseStatus().join()
        sut.resetLicense()

        verifySuspend {
            licenseServiceMock.refreshLicenceStatus()
            licenseServiceMock.resetSavedLicense()
        }
    }

    private fun license(
        isValid: Boolean = false,
        isFree: Boolean = false,
        isActive: Boolean = true,
        validity: Validity = Validity.Invalid,
        expiresOn: LocalDateTime = FUTURE
    ) = LicenseStatusResponse(
        id = Uuid.NIL,
        userId = "user",
        expiresOn = expiresOn,
        isActive = isActive,
        purchaseStore = PurchaseStore.Google,
        isValid = isValid,
        isFree = isFree,
        hadFree = false,
        validity = validity
    )

    @Test
    fun `licenseStatus should tell why the license is valid or not`() = runTest {
        listOf(
            null to SyncLicenseStatus.NoData,
            license(isValid = true, isFree = true) to SyncLicenseStatus.FreeSubscription(FUTURE, "Google"),
            license(isValid = true) to SyncLicenseStatus.Subscription(FUTURE, "Google"),
            license(validity = Validity.NotChecked) to SyncLicenseStatus.InvalidNotApproved,
            license(expiresOn = LocalDateTime(2000, 1, 1, 0, 0)) to SyncLicenseStatus.InvalidExpired,
            license(isActive = false) to SyncLicenseStatus.InvalidInactive,
            license() to SyncLicenseStatus.Invalid,
        ).forEach { (license, expected) ->
            every { licenseServiceMock.licenseStatus } returns MutableStateFlow(license)
            createSut()

            assertEquals(expected, sut.licenseStatus.first())
        }
    }

    @Test
    fun `emailToSupport should send license and environment details`() = runTest {
        every { licenseServiceMock.licenseStatus } returns MutableStateFlow(license(validity = Validity.Valid))
        every { authWrapperMock.userId } returns "user"
        every { platformMock.deviceName } returns "Pixel 9"
        every { platformMock.country } returns "CZ"

        sut.emailToSupport().join()

        verify {
            appServicesMock.launchEmail(
                "support@money-wallet.net",
                "#MoneyWallet ${BuildKonfig.VERSION_NAME} sync license support request",
                matches { body ->
                    listOf("License validity is Valid (id is ${Uuid.NIL})", "UserId=user", "Pixel 9", "Country=CZ")
                        .all { it in body.lines() }
                }
            )
        }
    }

    @Test
    fun `emailToSupport should work without license and device name`() = runTest {
        every { licenseServiceMock.licenseStatus } returns MutableStateFlow(null)
        every { platformMock.name } returns "Desktop"
        every { platformMock.deviceName } returns ""

        sut.emailToSupport().join()

        verify {
            appServicesMock.launchEmail(
                any(), any(), matches { "License validity is null (id is null)" in it && "Desktop\nFlavor=" in it }
            )
        }
    }

    private companion object {
        val FUTURE = LocalDateTime(2999, 1, 1, 0, 0)
    }
}
