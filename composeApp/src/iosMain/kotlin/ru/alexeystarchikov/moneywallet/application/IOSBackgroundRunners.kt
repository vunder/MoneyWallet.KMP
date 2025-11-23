package ru.alexeystarchikov.moneywallet.application

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.IOSPlatform
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.accounts.application.CalculateInterestUseCaseImpl
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactoryImpl
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.data.MemoProcessorImpl
import ru.alexeystarchikov.moneywallet.data.TimeServiceImpl
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsAccessorFactoryImpl
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardTotalsStorageImpl
import ru.alexeystarchikov.moneywallet.reports.application.ReportEnumeratorImpl
import ru.alexeystarchikov.moneywallet.services.DatabaseBackupProcessor
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceProcessor
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionProcessor
import ru.alexeystarchikov.moneywallet.synchroniation.data.service.IOSMSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchroniation.data.service.IOSYALWrapperImpl

fun runScheduledTransactions() {
    try {
        val hour = currentLocalDateTime().hour
        if (hour !in 8..22)
            return

        val database = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getMoneyWalletDatabaseInternalBuilder("moneywallet.sqlite")
            )
        )
        val memoProcessor = MemoProcessorImpl(StringResourceProviderImpl())
        val calculateInterestUseCase = CalculateInterestUseCaseImpl(database)
        val widgetHelper = IOSWidgetHelper()
        val notifier = IOSScheduledTransactionsNotifier()
        val permissionsController = IOSPermissionsController()
        print("IOSBackgroundRunners.runScheduledTransactions()")
        runBlocking {
            ScheduledTransactionProcessor(
                database,
                memoProcessor,
                calculateInterestUseCase,
                widgetHelper,
                notifier,
                permissionsController
            ).process(null)
        }
    } catch (ex: Throwable) {
        CrashesHelper.logError(ex, "IOSBackgroundRunners.runScheduledTransactions")
    }
}

fun runDatabaseMaintenance() {
    try {
        val database = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getMoneyWalletDatabaseInternalBuilder("moneywallet.sqlite")
            )
        )
        val dashboardStorage = DashboardTotalsStorageImpl(
            DataStoreFactoryImpl(IOSFileManager()),
            DashboardTotalsAccessorFactoryImpl()
        )
        val widgetHelper = IOSWidgetHelper()
        val notifier = IOSDatabaseMaintenanceNotifier()
        val platform = IOSPlatform()
        print("IOSBackgroundRunners.runDatabaseMaintenance()")
        runBlocking {
            DatabaseMaintenanceProcessor(
                database,
                dashboardStorage,
                widgetHelper,
                notifier,
                platform
            ).process(false)
        }
    } catch (ex: Throwable) {
        CrashesHelper.logError(ex, "IOSBackgroundRunners.runDatabaseMaintenance")
    }
}

@OptIn(ExperimentalSerializationApi::class)
fun runDatabaseBackup(periodic: Boolean): Int {
    Log.d("IOSBackgroundRunners", "runDatabaseBackup with $periodic")
    try {
        val platform = IOSPlatform()
        val fileManager = IOSFileManager()
        val dataStoreFactory = DataStoreFactoryImpl(fileManager)
        val databasePreferenceAccessor = DatabasePreferenceAccessorImpl(dataStoreFactory)
        val notifier = IOSDatabaseBackupNotifier(platform, databasePreferenceAccessor)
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
            databasePreferenceAccessor,
            IOSMSALWrapperImpl(
                "OneDriveStorageALWrapper",
                arrayOf("files.readwrite"),
                timeService
            ),
            yalWrapper = IOSYALWrapperImpl(
                clientId = BuildKonfig.YANDEX_CLIENT_ID,
                clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                scopes = emptyArray(),
                jwtResult = false,
                dataStoreFactory = dataStoreFactory,
                client = httpClient,
                json = json,
                timeService
            )
        )
        val cloudStorageFactory =
            CloudStorageFactoryImpl(databasePreferenceAccessor, httpClient, json)
        val database = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getMoneyWalletDatabaseInternalBuilder("moneywallet.sqlite")
            )
        )
        val storageProvider = IOSCustomReportStorageProvider(fileManager)
        val reportEnumerator = ReportEnumeratorImpl(storageProvider)
        val syncPreferences = SynchronizationPreferenceAccessorImpl(dataStoreFactory)
        print("IOSBackgroundRunners.runDatabaseBackup()")
        runBlocking {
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
                    AnalyticsPreferenceAccessorImpl(dataStoreFactory, IOSAppTracerConfigurator()),
                    ApplicationPreferenceAccessorImpl(dataStoreFactory, platform),
                    ConfirmationsPreferenceAccessorImpl(dataStoreFactory),
                    DataExportPreferenceAccessorImpl(dataStoreFactory, platform),
                    databasePreferenceAccessor,
                    TransactionPreferenceAccessorImpl(dataStoreFactory, IOSCrypto())
                ),
                platform = platform
            ).process(null, null, periodic, {})
        }
        return runBlocking { databasePreferenceAccessor.autoBackupPeriodFlow.first().days }
    } catch (ex: Throwable) {
        CrashesHelper.logError(ex, "IOSBackgroundRunners.runDatabaseBackup")
        return -1
    }
}
