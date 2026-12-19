package ru.alexeystarchikov.moneywallet.application

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlin.concurrent.Volatile
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_backup_gave_up
import moneywallet.composeapp.generated.resources.notifications_backup_title
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.services.BackupOutcome
import ru.alexeystarchikov.moneywallet.services.BackupRetryPolicy
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.IOSCrashLogger
import ru.alexeystarchikov.moneywallet.IOSPlatform
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.accounts.application.CalculateInterestUseCaseImpl
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactoryImpl
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.data.MemoProcessorImpl
import ru.alexeystarchikov.moneywallet.data.TimeServiceImpl
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.application.IOSSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsAccessorFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsStorageImpl
import ru.alexeystarchikov.moneywallet.preferences.database.application.ensureInterruptedRestoreRecovered
import ru.alexeystarchikov.moneywallet.reports.application.ReportEnumeratorImpl
import ru.alexeystarchikov.moneywallet.services.DatabaseBackupProcessor
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceProcessor
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionProcessor
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.IOSAppleWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.IOSMSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.IOSYALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.ServerLicenseServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.SyncServiceImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import kotlin.time.Duration.Companion.seconds

fun runScheduledTransactions(): Int {
    val crashLogger = IOSCrashLogger()
    try {
        val hour = currentLocalDateTime().hour
        if (hour !in 8..22)
            return scheduledTransactionsSuccessMask

        ensureInterruptedRestoreRecovered()
        val database = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(getDatabaseBuilder("moneywallet.sqlite"))
        )
        val memoProcessor = MemoProcessorImpl(StringResourceProviderImpl())
        val calculateInterestUseCase = CalculateInterestUseCaseImpl(database)
        val widgetHelper = IOSWidgetHelper()
        val notifier = IOSScheduledTransactionsNotifier()
        val permissionsController = IOSPermissionsController()
        val platform = IOSPlatform()
        val fileManager = IOSFileManager()
        val dataStoreFactory = DataStoreFactoryImpl(fileManager)
        val transactionPreferences =
            TransactionPreferenceAccessorImpl(dataStoreFactory, IOSCrypto(), crashLogger)

        // Checking if synchronization is enabled to run it first
        val syncPreferences = SynchronizationPreferenceAccessorImpl(dataStoreFactory)

        print("IOSBackgroundRunners.runScheduledTransactions()")
        return runBlocking {
            var synchronizationStatusProvider: IOSSynchronizationStatusProvider? = null
            var syncWasExecuted = false
            val useWifiOnlyForSync = syncPreferences.autoSyncWifiOnlyFlow.first()
            if (syncPreferences.syncEnabledFlow.first() && !syncPreferences.autoSyncEnabledFlow.first()) {
                val json = Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    allowStructuredMapKeys = true
                    coerceInputValues = true
                    useArrayPolymorphism = true
                    prettyPrint = true
                    encodeDefaults = true
                    allowTrailingComma = true
                }
                val httpClient = HttpClient(Darwin.create()) {
                    install(ContentNegotiation) {
                        json(json)
                    }
                    install(HttpCookies)
//        install(HttpRequestRetry) {
//            maxRetries = 5
//            retryOnExceptionIf { request, cause ->
//                cause is SocketTimeoutException
//                        || cause is HttpRequestTimeoutException
//            }
//            exponentialDelay()
//        }
                }
                val appPreferences =
                    ApplicationPreferenceAccessorImpl(dataStoreFactory, platform, crashLogger)
                val syncService = SyncServiceImpl(httpClient, crashLogger)
                val dashboardStorage = DashboardTotalsStorageImpl(
                    dataStoreFactory,
                    DashboardTotalsAccessorFactoryImpl()
                )
                val widgetHelper = IOSWidgetHelper()
                val timeService = TimeServiceImpl()
                val authenticator = GenericALWrapperImpl(
                    syncPreferenceAccessor = syncPreferences,
                    authLayerWrappers = listOf(
                        IOSMSALWrapperImpl(
                            name = "SyncMSALWrapper",
                            scopes = arrayOf(
                                "api://${BuildKonfig.MSAL_CLIENT_ID}/Sync",
                                "api://${BuildKonfig.MSAL_CLIENT_ID}/Purchases"
                            ),
                            timeService = timeService,
                            crashLogger = crashLogger
                        ),
                        IOSYALWrapperImpl(
                            clientId = BuildKonfig.YANDEX_CLIENT_ID,
                            clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                            scopes = arrayOf(
                                "api://${BuildKonfig.MSAL_CLIENT_ID}/Sync",
                                "api://${BuildKonfig.MSAL_CLIENT_ID}/Purchases"
                            ),
                            jwtResult = true,
                            dataStoreFactory = dataStoreFactory,
                            client = httpClient,
                            json = json,
                            timeService = timeService,
                            crashLogger = crashLogger
                        ),
                        IOSAppleWrapperImpl(
                            timeService = timeService,
                            dataStoreFactory = dataStoreFactory,
                            crashLogger = crashLogger
                        )
                    )
                )
                val appService = IOSAppServices()
                val appAnalytics = IOSAppAnalytics()
//                val purchaseService = ServerLicenseServiceImpl(httpClient, crashLogger)
                val connectivity = Connectivity {}
                synchronizationStatusProvider = IOSSynchronizationStatusProvider(
                    syncService = syncService,
                    authenticator = authenticator,
//                    purchaseService = purchaseService,
                    httpClient = httpClient,
                    wdb = WorkDatabase.createInstance(getDatabaseBuilder("work.sqlite")),
                    syncPreferenceAccessor = syncPreferences,
                    appPreferenceAccessor = appPreferences,
                    dashboardStorage = dashboardStorage,
                    widgetHelper = widgetHelper,
                    fileManager = fileManager,
                    appServices = appService,
                    connectivity = connectivity,
                    platform = platform,
                    crashLogger = crashLogger,
                    appAnalytics = appAnalytics
                )
            }
            var shouldRerunSync = false
            ScheduledTransactionProcessor(
                database,
                memoProcessor,
                calculateInterestUseCase,
                widgetHelper,
                notifier,
                permissionsController,
                platform,
                transactionPreferences
            ).process(null, {
                synchronizationStatusProvider?.let {
                    print("IOSBackgroundRunners.runScheduledTransactions() - run sync before schedule notifications")
                    it.singleAutoLaunch(
                        wifiOnly = useWifiOnlyForSync,
                        tags = "ScheduledTransactionProcessor Presync"
                    ).join()
                    print("IOSBackgroundRunners.runScheduledTransactions() - run sync end before schedule notifications")
                    syncWasExecuted = true
                }
                shouldRerunSync = true
            })
            if (shouldRerunSync) {
                synchronizationStatusProvider?.let {
                    print("IOSBackgroundRunners.runScheduledTransactions() - run sync after schedule notifications")
                    it.singleAutoLaunch(
                        wifiOnly = useWifiOnlyForSync,
                        tags = "ScheduledTransactionProcessor Rerun"
                    ).join()
                    print("IOSBackgroundRunners.runScheduledTransactions() - run sync end after schedule notifications")
                    syncWasExecuted = true
                }
            }

            if (syncWasExecuted) {
                scheduledTransactionsSuccessMask or scheduledTransactionsSyncPerformedMask
            } else {
                scheduledTransactionsSuccessMask
            }
        }
    } catch (ex: Throwable) {
        crashLogger.logError(ex, "IOSBackgroundRunners.runScheduledTransactions")
    }

    return 0
}

fun runDatabaseMaintenance(): Boolean {
    val crashLogger = IOSCrashLogger()
    try {
        ensureInterruptedRestoreRecovered()
        val database = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(getDatabaseBuilder("moneywallet.sqlite"))
        )
        val dataStoreFactory = DataStoreFactoryImpl(IOSFileManager())
        val dashboardStorage = DashboardTotalsStorageImpl(
            dataStoreFactory,
            DashboardTotalsAccessorFactoryImpl()
        )
        val widgetHelper = IOSWidgetHelper()
        val notifier = IOSDatabaseMaintenanceNotifier()
        val platform = IOSPlatform()
        val transactionPreferences =
            TransactionPreferenceAccessorImpl(dataStoreFactory, IOSCrypto(), crashLogger)
        print("IOSBackgroundRunners.runDatabaseMaintenance()")
        runBlocking {
            DatabaseMaintenanceProcessor(
                database,
                dashboardStorage,
                widgetHelper,
                notifier,
                platform,
                transactionPreferences,
                crashLogger
            ).process(false)
        }
        return true
    } catch (ex: Throwable) {
        crashLogger.logError(ex, "IOSBackgroundRunners.runDatabaseMaintenance")
        return false
    }
}

@OptIn(ExperimentalSerializationApi::class)
fun runDatabaseBackup(periodic: Boolean): Int {
    Log.d("IOSBackgroundRunners", "runDatabaseBackup with $periodic")
    val crashLogger = IOSCrashLogger()
    try {
        val platform = IOSPlatform()
        val fileManager = IOSFileManager()
        val dataStoreFactory = DataStoreFactoryImpl(fileManager)
        val databasePreferenceAccessor = DatabasePreferenceAccessorImpl(dataStoreFactory)
        val notifier = IOSDatabaseBackupNotifier(platform, quiet = periodic)
        val timeService = TimeServiceImpl()
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            allowStructuredMapKeys = true
            coerceInputValues = true
            useArrayPolymorphism = true
            prettyPrint = true
            encodeDefaults = true
            allowTrailingComma = true
        }
        val httpClient = HttpClient(Darwin.create()) {
            install(ContentNegotiation) {
                json(json)
            }
            install(HttpCookies)
//        install(HttpRequestRetry) {
//            maxRetries = 5
//            retryOnExceptionIf { request, cause ->
//                cause is SocketTimeoutException
//                        || cause is HttpRequestTimeoutException
//            }
//            exponentialDelay()
//        }
        }

        val authenticator = GenericCloudStorageALWrapperImpl(
            preferenceAccessor = databasePreferenceAccessor,
            authLayerWrappers = listOf(
                IOSMSALWrapperImpl(
                    "OneDriveStorageALWrapper",
                    arrayOf("files.readwrite"),
                    timeService,
                    crashLogger
                ),
                IOSYALWrapperImpl(
                    clientId = BuildKonfig.YANDEX_CLIENT_ID,
                    clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                    scopes = emptyArray(),
                    jwtResult = false,
                    dataStoreFactory = dataStoreFactory,
                    client = httpClient,
                    json = json,
                    timeService = timeService,
                    crashLogger = crashLogger
                )
            )
        )
        val cloudStorageFactory =
            CloudStorageFactoryImpl(databasePreferenceAccessor, httpClient, json, crashLogger)
        ensureInterruptedRestoreRecovered()
        val database = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(getDatabaseBuilder("moneywallet.sqlite"))
        )
        val storageProvider = IOSCustomReportStorageProvider(fileManager)
        val reportEnumerator = ReportEnumeratorImpl(storageProvider)
        val syncPreferences = SynchronizationPreferenceAccessorImpl(dataStoreFactory)
        print("IOSBackgroundRunners.runDatabaseBackup()")
        val outcome = runBlocking {
            val job = async {
            DatabaseBackupProcessor(
                notifier = notifier,
                authenticator = authenticator,
                preferences = databasePreferenceAccessor,
                cloudStorageFactory = cloudStorageFactory,
                timeService = timeService,
                fileManager = fileManager,
                database = database,
                reportEnumerator = reportEnumerator,
                storageProvider = storageProvider,
                syncPreferences = syncPreferences,
                preferencesToBackup = listOf(
                    //AnalyticsPreferenceAccessorImpl(dataStoreFactory, IOSAppTracerConfigurator()),
                    ApplicationPreferenceAccessorImpl(dataStoreFactory, platform, crashLogger),
                    ConfirmationsPreferenceAccessorImpl(dataStoreFactory),
                    DataExportPreferenceAccessorImpl(dataStoreFactory, platform),
                    databasePreferenceAccessor,
                    TransactionPreferenceAccessorImpl(dataStoreFactory, IOSCrypto(), crashLogger)
                ),
                platform = platform,
                crashLogger = crashLogger
            ).process(null, null, periodic, {})
            }
            // only the periodic task is cancelled by an iOS expiration handler
            if (periodic) currentBackupJob = job
            try {
                job.await()
            } catch (_: CancellationException) {
                BackupOutcome.Interrupted
            } finally {
                if (periodic) currentBackupJob = null
            }
        }
        if (!periodic) return if (outcome == BackupOutcome.Success) 1 else -1
        return runBlocking { nextBackupRunMinutes(outcome, databasePreferenceAccessor, notifier, timeService) }
    } catch (ex: Throwable) {
        crashLogger.logError(
            ex,
            "IOSBackgroundRunners.runDatabaseBackup",
            mutableMapOf("periodic" to periodic.toString())
        )
        if (!periodic) return -1
        // counts toward the retry limit, so a run that always crashes during setup still gives up
        return runCatching {
            val fileManager = IOSFileManager()
            runBlocking {
                nextBackupRunMinutes(
                    BackupOutcome.Failed,
                    DatabasePreferenceAccessorImpl(DataStoreFactoryImpl(fileManager)),
                    IOSDatabaseBackupNotifier(IOSPlatform(), quiet = true),
                    TimeServiceImpl()
                )
            }
        }.getOrDefault(BackupRetryPolicy.RETRY_DELAY_MINUTES)
    }
}

@Volatile
private var currentBackupJob: Job? = null

// Called from the iOS task expiration handler: the attempt is discarded (upload cancelled, temp file deleted), never resumed
fun cancelDatabaseBackup() {
    currentBackupJob?.cancel()
}

// Returns minutes until the next automatic backup attempt
private suspend fun nextBackupRunMinutes(
    outcome: BackupOutcome,
    preferences: DatabasePreferenceAccessor,
    notifier: IOSDatabaseBackupNotifier,
    timeService: TimeService
): Int {
    val periodDays = preferences.autoBackupPeriodFlow.first().days
    val next = BackupRetryPolicy.next(outcome, preferences.autoBackupFailuresFlow.first(), periodDays)
    preferences.setAutoBackupFailures(next.consecutiveFailures)
    if (next.gaveUp) {
        notifier.gaveUp(
            getString(Res.string.notifications_backup_title),
            getString(
                Res.string.notifications_backup_gave_up,
                BackupRetryPolicy.MAX_ATTEMPTS.toString(),
                notifier.lastError.ifBlank { outcome.name },
                timeService.getLocalDateTime().date.plus(periodDays, DateTimeUnit.DAY).toString()
            )
        )
    }
    return next.delayMinutes
}

@OptIn(ExperimentalSerializationApi::class)
fun runBackupTokenRefresh(): Boolean {
    val crashLogger = IOSCrashLogger()
    try {
        val fileManager = IOSFileManager()
        val dataStoreFactory = DataStoreFactoryImpl(fileManager)
        val databasePreferenceAccessor = DatabasePreferenceAccessorImpl(dataStoreFactory)
        val timeService = TimeServiceImpl()
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            allowStructuredMapKeys = true
            coerceInputValues = true
            useArrayPolymorphism = true
            prettyPrint = true
            encodeDefaults = true
            allowTrailingComma = true
        }
        val httpClient = HttpClient(Darwin.create()) {
            install(ContentNegotiation) {
                json(json)
            }
            install(HttpCookies)
//        install(HttpRequestRetry) {
//            maxRetries = 5
//            retryOnExceptionIf { request, cause ->
//                cause is SocketTimeoutException
//                        || cause is HttpRequestTimeoutException
//            }
//            exponentialDelay()
//        }
        }
        val wrapper = GenericCloudStorageALWrapperImpl(
            preferenceAccessor = databasePreferenceAccessor,
            authLayerWrappers = listOf(
                IOSMSALWrapperImpl(
                    "OneDriveStorageALWrapper",
                    arrayOf("files.readwrite"),
                    timeService,
                    crashLogger
                ),
                IOSYALWrapperImpl(
                    clientId = BuildKonfig.YANDEX_CLIENT_ID,
                    clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                    scopes = emptyArray(),
                    jwtResult = false,
                    dataStoreFactory = dataStoreFactory,
                    client = httpClient,
                    json = json,
                    timeService = timeService,
                    crashLogger = crashLogger
                )
            )
        )

        runBlocking {
            if (!wrapper.initialize()) {
                Log.d("TokenRefreshWorker", "starting sign-in scope")
                val channel = Channel<AuthState>()
                val job = Job()
                val scope = CoroutineScope(Dispatchers.IO + job)
                scope.launch {
                    wrapper.state
                        .onEach { Log.d("TokenRefreshWorker", "wrapper.state=$it") }
                        .filter { it.isDeterministic() }
                        .collect { state ->
                            channel.send(state)
                            Log.d("TokenRefreshWorker", "cancelling collect")
                            cancel()
                        }
                }
                scope.launch {
                    Log.d("TokenRefreshWorker", "receiving state in channel")
                    if (channel.receive() == AuthState.SignedIn) {
                        Log.d("TokenRefreshWorker", "signed-in")
                        scope.cancel()
                    }
                }
                scope.launch {
                    delay(60.seconds)
                    Log.d("TokenRefreshWorker", "cancelling await due to timeout")
                    scope.cancel()
                }
                Log.d("TokenRefreshWorker", "starting to wait for sign-in to complete...")
                try {
                    job.join()
                } catch (e: Throwable) {
                    Log.d("TokenRefreshWorker", "error job wait - ${e.message}")
                }
                Log.d("TokenRefreshWorker", "sign-in to completed!")
            } else {
                Log.d("TokenRefreshWorker", "already signed-in")
            }
            Log.d("TokenRefreshWorker", "finishing worker")
        }
        return true
    } catch (ex: Throwable) {
        crashLogger.logError(ex, "IOSBackgroundRunners.runBackupTokenRefresh")
        return false
    }
}

const val scheduledTransactionsSuccessMask = 1
const val scheduledTransactionsSyncPerformedMask = 1 shl 1
