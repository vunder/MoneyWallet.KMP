package ru.alexeystarchikov.moneywallet.application

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus
import ru.alexeystarchikov.moneywallet.synchronization.JVMSynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationOptions
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService

class JVMSynchronizationStatusProvider(
    private val syncService: SyncService,
    private val authenticator: AuthLayerWrapper,
    private val purchaseService: ServerLicenseService,
    private val httpClient: HttpClient,
    private val wdb: WorkDatabase,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val fileManager: FileManager,
    private val appServices: AppServices,
    private val connectivity: Connectivity,
) : SynchronizationStatusProvider {
    override val syncInProgress: Flow<Boolean> = flowOf(false)
    override val syncRunStatus: Flow<SyncRunStatus> = flowOf(SyncRunStatus(true, 0, null))
    override val isRunning: Boolean = false

    override fun launchOnce(authUserId: String, authHeader: String) {
        CoroutineScope(Dispatchers.IO).launch {
            JVMSynchronizationWorker(
                options = SynchronizationOptions.once(
                    userId = authUserId,
                    authHeader = authHeader,
                    wifiOnly = connectivity.status().let { it.isConnected && !it.isMetered }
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
                appServices = appServices
            ).start()
        }
    }

    override fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean) {
        GlobalBus.post(ShowSnackbarMessageEvent("Periodical synchronization is not available yet on desktop"))
    }

    override fun cancelPeriodical() {
    }
}