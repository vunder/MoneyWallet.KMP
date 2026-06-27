package ru.alexeystarchikov.moneywallet.main_screen.application

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import platform.Foundation.NSThread
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus
import ru.alexeystarchikov.moneywallet.synchronization.IOSSynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationOptions
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class IOSSynchronizationStatusProvider(
    private val syncService: SyncService,
    private val authenticator: AuthLayerWrapper,
    private val purchaseService: ServerLicenseService,
    private val httpClient: HttpClient,
    private val wdb: IWorkDatabase,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val fileManager: FileManager,
    private val appServices: AppServices,
    private val connectivity: Connectivity,
    private val platform: Platform,
    private val crashLogger: CrashLogger,
    private val appAnalytics: AppAnalytics
) : SynchronizationStatusProvider {
    private fun infiniteLoop() = flow {
        while (true) {
            Log.d("", "iteration")
            emit(Unit)
            delay(1.seconds)
        }
    }

    private val currentThread = MutableStateFlow<NSThread?>(null)

    override val workName: String = IOSSynchronizationWorker::class.qualifiedName ?: ""

    override val syncInProgress: Flow<Boolean> = currentThread
        .flatMapLatest { thread ->
            if (thread == null)
                flowOf(null)
            else
                infiniteLoop()
                    .map { thread }
                    .onEach {
                        if (it.cancelled || it.finished)
                            currentThread.update { null }
                    }
        }
        .onEach {
            Log.d(
                "",
                "NSThread: isMainThread=${it?.isMainThread} executing=${it?.executing} finished=${it?.finished} cancelled=${it?.cancelled}"
            )
        }
        .map { it?.executing == true }
    override val isRunning: Boolean = currentThread.value?.executing == true
    override val autoSyncTimeout: Int = 3
    override val syncRunStatus: Flow<SyncRunStatus> = flowOf(SyncRunStatus(true, 0, null))

    override fun manualLaunch(authUserId: String, authHeader: String) {
        val worker = IOSSynchronizationWorker(
            options = SynchronizationOptions.manual(
                userId = authUserId,
                authHeader = authHeader
            ),
            syncService = syncService,
            authWrapper = authenticator,
            purchaseService = purchaseService,
            httpClient = httpClient,
            wdb = wdb,
            syncPreferenceAccessor = syncPreferenceAccessor,
            appPreferenceAccessor = appPreferenceAccessor,
            dashboardStorage = dashboardStorage,
            widgetHelper = widgetHelper,
            fileManager = fileManager,
            appServices = appServices,
            platform = platform,
            crashLogger = crashLogger,
            appAnalytics = appAnalytics
        )
        val thread = NSThread { worker.run() }
        currentThread.update { thread }
        thread.start()
    }

    override fun singleAutoLaunch(wifiOnly: Boolean, authUserId: String, authHeader: String) =
        CoroutineScope(Dispatchers.IO).launch {
            val status = connectivity.status()
            if (status.isConnected && (!wifiOnly || !status.isMetered)) {
                val worker = IOSSynchronizationWorker(
                    options = SynchronizationOptions.auto(
                        userId = authUserId,
                        authHeader = authHeader,
                        wifiOnly = wifiOnly
                    ),
                    syncService = syncService,
                    authWrapper = authenticator,
                    purchaseService = purchaseService,
                    httpClient = httpClient,
                    wdb = wdb,
                    syncPreferenceAccessor = syncPreferenceAccessor,
                    appPreferenceAccessor = appPreferenceAccessor,
                    dashboardStorage = dashboardStorage,
                    widgetHelper = widgetHelper,
                    fileManager = fileManager,
                    appServices = appServices,
                    platform = platform,
                    crashLogger = crashLogger,
                    appAnalytics = appAnalytics
                )
                val thread = NSThread { worker.run() }
                currentThread.update { thread }
                thread.start()
            }
        }

    override fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean) {
//        GlobalBus.post(ShowSnackbarMessageEvent("Periodical synchronization is not available yet on iOS"))
        Log.w("", "Periodical synchronization is not available yet on iOS")
    }

    override fun cancelPeriodical() {
    }

    override fun syncWithOptions(options: NotificationSyncConflictResolution) =
        CoroutineScope(Dispatchers.IO).launch {
            val status = connectivity.status()
            if (status.isConnected && (!options.wifiOnly || !status.isMetered)) {
                val worker = IOSSynchronizationWorker(
                    options = when (options) {
                        is NotificationSyncConflictResolution.ReplaceData ->
                            SynchronizationOptions.continueReplace(options)

                        is NotificationSyncConflictResolution.NormalSync ->
                            SynchronizationOptions.continueNormal(options)

                        else -> return@launch
                    },
                    syncService = syncService,
                    authWrapper = authenticator,
                    purchaseService = purchaseService,
                    httpClient = httpClient,
                    wdb = wdb,
                    syncPreferenceAccessor = syncPreferenceAccessor,
                    appPreferenceAccessor = appPreferenceAccessor,
                    dashboardStorage = dashboardStorage,
                    widgetHelper = widgetHelper,
                    fileManager = fileManager,
                    appServices = appServices,
                    platform = platform,
                    crashLogger = crashLogger,
                    appAnalytics = appAnalytics
                )
                val thread = NSThread { worker.run() }
                currentThread.update { thread }
                thread.start()
            }
        }
}
