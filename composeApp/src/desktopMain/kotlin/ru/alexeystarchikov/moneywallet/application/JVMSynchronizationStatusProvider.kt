package ru.alexeystarchikov.moneywallet.application

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import ru.alexeystarchikov.moneywallet.synchronization.JVMSynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.RunningSyncs
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationOptions
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class JVMSynchronizationStatusProvider(
    private val syncService: SyncService,
    private val authenticator: AuthLayerWrapper,
//    private val purchaseService: ServerLicenseService,
    private val httpClient: HttpClient,
    private val wdb: IWorkDatabase,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val fileManager: FileManager,
    private val appServices: AppServices,
    private val connectivity: Connectivity,
    private val crashLogger: CrashLogger,
    private val appAnalytics: AppAnalytics,
    private val platform: Platform,
) : SynchronizationStatusProvider {
    private fun infiniteLoop() = flow {
        while (true) {
            Log.d("", "iteration")
            emit(Unit)
            delay(1000.milliseconds)
        }
    }

    private val currentThread = MutableStateFlow<Thread?>(null)

    override val workName: String = JVMSynchronizationWorker::class.qualifiedName ?: ""

    override val syncInProgress: Flow<Boolean> = currentThread
        .flatMapLatest { thread ->
            if (thread == null)
                flowOf(null)
            else
                infiniteLoop()
                    .map { thread }
                    .onEach {
                        if (it.state == Thread.State.TERMINATED)
                            currentThread.update { null }
                    }
        }
        .onEach {
            Log.d(
                "",
                "Thread: State=${it?.state} isAlive=${it?.isAlive} isDaemon=${it?.isDaemon} isInterrupted=${it?.isInterrupted}"
            )
        }
        .map { it?.isAlive == true }
    override val isRunning: Boolean = currentThread.value?.isAlive == true
    override val autoSyncTimeout: Int = 3
    override val syncRunStatus: Flow<SyncRunStatus> = flowOf(SyncRunStatus(true, 0, null))

    override fun manualLaunch(authUserId: String, authHeader: String) {
        val thread = JVMSynchronizationWorker(
            options = SynchronizationOptions.manual(
                userId = authUserId,
                authHeader = authHeader
            ),
            syncService = syncService,
            authWrapper = authenticator,
//            purchaseService = purchaseService,
            httpClient = httpClient,
            wdb = wdb,
            syncPreferenceAccessor = syncPreferenceAccessor,
            appPreferenceAccessor = appPreferenceAccessor,
            dashboardStorage = dashboardStorage,
            widgetHelper = widgetHelper,
            fileManager = fileManager,
            appServices = appServices,
            crashLogger = crashLogger,
            appAnalytics = appAnalytics,
            platform = platform
        )
        currentThread.update { thread }
        thread.start()
    }

    override fun singleAutoLaunch(
        wifiOnly: Boolean,
        authUserId: String,
        authHeader: String,
        tags: String
    ) =
        // Checking connectivity type and if autosync is enabled for none-wifi connection
        CoroutineScope(Dispatchers.IO).launch {
            val status = connectivity.status()
            if (status.isConnected && (!wifiOnly || !status.isMetered)) {
                val thread = JVMSynchronizationWorker(
                    options = SynchronizationOptions.auto(
                        userId = authUserId,
                        authHeader = authHeader,
                        wifiOnly = wifiOnly,
                        tags = tags
                    ),
                    syncService = syncService,
                    authWrapper = authenticator,
//                    purchaseService = purchaseService,
                    httpClient = httpClient,
                    wdb = wdb,
                    syncPreferenceAccessor = syncPreferenceAccessor,
                    appPreferenceAccessor = appPreferenceAccessor,
                    dashboardStorage = dashboardStorage,
                    widgetHelper = widgetHelper,
                    fileManager = fileManager,
                    appServices = appServices,
                    crashLogger = crashLogger,
                    appAnalytics = appAnalytics,
                    platform = platform
                )
                currentThread.update { thread }
                thread.start()
            }
        }

    override fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean) {
//        GlobalBus.post(ShowSnackbarMessageEvent("Periodical synchronization is not available yet on desktop"))
        Log.w("", "Periodical synchronization is not available yet on desktop")
    }

    override fun cancelPeriodical() {
    }

    override suspend fun stopRunning() = RunningSyncs.shared.stop()

    override fun syncWithOptions(options: NotificationSyncConflictResolution) =
        CoroutineScope(Dispatchers.IO).launch {
            val status = connectivity.status()
            if (status.isConnected && (!options.wifiOnly || !status.isMetered)) {
                val thread = JVMSynchronizationWorker(
                    options = when (options) {
                        is NotificationSyncConflictResolution.ReplaceData ->
                            SynchronizationOptions.continueReplace(options)

                        is NotificationSyncConflictResolution.NormalSync ->
                            SynchronizationOptions.continueNormal(options)

                        else -> return@launch
                    },
                    syncService = syncService,
                    authWrapper = authenticator,
//                    purchaseService = purchaseService,
                    httpClient = httpClient,
                    wdb = wdb,
                    syncPreferenceAccessor = syncPreferenceAccessor,
                    appPreferenceAccessor = appPreferenceAccessor,
                    dashboardStorage = dashboardStorage,
                    widgetHelper = widgetHelper,
                    fileManager = fileManager,
                    appServices = appServices,
                    crashLogger = crashLogger,
                    appAnalytics = appAnalytics,
                    platform = platform
                )
                currentThread.update { thread }
                thread.start()
            }
        }
}
