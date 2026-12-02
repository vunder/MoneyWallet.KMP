package ru.alexeystarchikov.moneywallet.di

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.IOSCrashLogger
import ru.alexeystarchikov.moneywallet.application.ApplicationThemeDetectorImpl
import ru.alexeystarchikov.moneywallet.application.IOSAppAnalytics
import ru.alexeystarchikov.moneywallet.application.IOSAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.IOSAppServices
import ru.alexeystarchikov.moneywallet.application.IOSAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.IOSBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.IOSBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.IOSCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.IOSDatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.application.IOSDatabaseMaintenanceNotifier
import ru.alexeystarchikov.moneywallet.application.IOSFileManager
import ru.alexeystarchikov.moneywallet.application.IOSPermissionsController
import ru.alexeystarchikov.moneywallet.application.IOSScheduledTransactionsNotifier
import ru.alexeystarchikov.moneywallet.application.IOSShortcutsProvider
import ru.alexeystarchikov.moneywallet.application.IOSSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.IOSWidgetHelper
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.IOSBiometricSystemManager
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.IOSMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.getDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.domain.DatabaseMaintenanceNotifier
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.ScheduledTransactionsNotifier
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.IOSScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.locationikit.locationKitModule
import ru.alexeystarchikov.moneywallet.main_screen.application.IOSSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.ShortcutsPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.IOSAppleWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.IOSMSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.IOSPaymentService
import ru.alexeystarchikov.moneywallet.synchronization.data.service.IOSYALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
actual val platformModule = module {
    singleOf(::IOSCrashLogger).bind<CrashLogger>()
    factoryOf(::IOSAppServices).bind<AppServices>()
    factoryOf(::IOSFileManager).bind<FileManager>()
    factory<BackupBackgroundJob> {
        IOSBackupBackgroundJob(
            authenticator = get(named("GenericCloudStorageAuthenticator")),
            wdb = get(),
            database = get(),
            preferencesToBackup = getAll(),
            reportEnumerator = get(),
            storageProvider = get(),
            cloudStorageFactory = get(),
            syncPreferences = get(),
            timeService = get(),
            fileManager = get(),
            crashLogger = get(),
            databasePreferences = get()
        )
    }
    factoryOf(::IOSBiometricSystemManager).bind<BiometricSystemManager>()
    factoryOf(::IOSAppReviewLauncher).bind<AppReviewLauncher>()
    factoryOf(::IOSMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::IOSAppAnalytics).bind<AppAnalytics>()
    singleOf(::IOSCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    factoryOf(::IOSSystemContactsProvider).bind<SystemContactsProvider>()
    factoryOf(::IOSAppTracerConfigurator).bind<AppTracerConfigurator>()
    factoryOf(::IOSWidgetHelper).bind<WidgetHelper>()
    factoryOf(::IOSBackgroundWorkerHelper).bind<BackgroundWorkerHelper>()
    factoryOf(::IOSScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
    factoryOf(::IOSShortcutsProvider).bind<ShortcutsProvider>()
    single {
        Connectivity {}
    }.bind<Connectivity>()
    factoryOf(::IOSPaymentService).bind<PaymentService>()
    factoryOf(::IOSPermissionsController).bind<PermissionsController>()

    // Preferences
    singleOf(::ShortcutsPreferenceSection).bind<PlatformSpecificPreferenceSection>()
    if (Platform.isDebugBinary) {
        singleOf(::BGTasksPreferencesSection).bind<PlatformSpecificPreferenceSection>()
    }

    singleOf(::IOSScheduledTransactionsNotifier).bind<ScheduledTransactionsNotifier>()
    singleOf(::IOSDatabaseMaintenanceNotifier).bind<DatabaseMaintenanceNotifier>()
    singleOf(::IOSDatabaseBackupNotifier).bind<DatabaseBackupNotifier>()

    singleOf(::ApplicationThemeDetectorImpl).bind<ApplicationThemeDetector>()

    includes(locationKitModule)
}

actual val databaseModule = module {
    single {
        MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getDatabaseBuilder("moneywallet.sqlite")
            )
        )
    }.bind<MoneyWalletDatabase>().bind<IMoneyWalletDatabase>()
    single {
        WorkDatabase.createInstance(getDatabaseBuilder("work.sqlite"))
    }.bind<WorkDatabase>().bind<IWorkDatabase>()
}

actual val synchronizationModule = module {
    single<SynchronizationStatusProvider> {
        IOSSynchronizationStatusProvider(
            syncService = get(),
            authenticator = get(named("GenericSync")),
//            purchaseService = get(),
            httpClient = get(),
            wdb = get(),
            syncPreferenceAccessor = get(),
            appPreferenceAccessor = get(),
            dashboardStorage = get(),
            widgetHelper = get(),
            fileManager = get(),
            appServices = get(),
            connectivity = get(),
            platform = get(),
            crashLogger = get(),
            appAnalytics = get()
        )
    }
    single<SynchronizationAuthenticationProvider>(named("sync-msal")) {
        IOSMSALWrapperImpl(
            name = "SyncMSALWrapper",
            scopes = arrayOf(
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Sync",
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Purchases"
            ),
            timeService = get(),
            crashLogger = get()
        )
    }
    single<SynchronizationAuthenticationProvider>(named("sync-yal")) {
        IOSYALWrapperImpl(
            clientId = BuildKonfig.YANDEX_CLIENT_ID,
            clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
            scopes = arrayOf(
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Sync",
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Purchases"
            ),
            jwtResult = true,
            dataStoreFactory = get(),
            client = get(),
            json = get(),
            timeService = get(),
            crashLogger = get()
        )
    }
    single<SynchronizationAuthenticationProvider>(named("sync-apple")) {
        IOSAppleWrapperImpl(
            timeService = get(),
            dataStoreFactory = get(),
            crashLogger = get()
        )
    }
    single<AuthLayerWrapper>(named("GenericSync")) {
        GenericALWrapperImpl(
            syncPreferenceAccessor = get(),
            authLayerWrappers = getAll()
        )
    }
}

actual val cloudBackupModule = module {
    single<CloudStorageAuthenticationProvider>(named("storage-msal")) {
        IOSMSALWrapperImpl(
            name = "OneDriveStorageALWrapper",
            scopes = arrayOf("files.readwrite"),
            timeService = get(),
            crashLogger = get()
        )
    }
    single<CloudStorageAuthenticationProvider>(named("storage-yal")) {
        IOSYALWrapperImpl(
            clientId = BuildKonfig.YANDEX_CLIENT_ID,
            clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
            scopes = emptyArray(),
            jwtResult = false,
            dataStoreFactory = get(),
            client = get(),
            json = get(),
            timeService = get(),
            crashLogger = get()
        )
    }
    single<AuthLayerWrapper>(named("GenericCloudStorageAuthenticator")) {
        GenericCloudStorageALWrapperImpl(
            preferenceAccessor = get(),
            authLayerWrappers = getAll()
        )
    }
}

actual val networkModule = module {
    single<HttpClient> {
        HttpClient(Darwin.create()) {
            initKtor(this@single)
            install(Logging) {
                logger = Logger.SIMPLE
                level = LogLevel.ALL
                filter {
                    it.headers[HttpHeaders.ContentType] != ContentType.Application.OctetStream.toString() &&
                            (it.body as? OutgoingContent.ByteArrayContent)?.contentType != ContentType.Application.OctetStream
                }
            }
        }
    }
}
