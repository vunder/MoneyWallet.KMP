package ru.alexeystarchikov.moneywallet.di

import android.content.Context
import dev.jordond.connectivity.AndroidConnectivity
import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.koin.androidx.workmanager.dsl.worker
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.AndroidCrashLogger
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.application.AccountWidgetViewModel
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListUpdateWorker
import ru.alexeystarchikov.moneywallet.accounts_list_widget.application.AccountsListWidgetViewModel
import ru.alexeystarchikov.moneywallet.application.AndroidAppAnalytics
import ru.alexeystarchikov.moneywallet.application.AndroidAppServices
import ru.alexeystarchikov.moneywallet.application.AndroidAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.AndroidBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.AndroidBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.AndroidCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.AndroidDatabaseBackupNotifier
import ru.alexeystarchikov.moneywallet.application.AndroidDatabaseMaintenanceNotifier
import ru.alexeystarchikov.moneywallet.application.AndroidFileManager
import ru.alexeystarchikov.moneywallet.application.AndroidPermissionsController
import ru.alexeystarchikov.moneywallet.application.AndroidSaveFileDialog
import ru.alexeystarchikov.moneywallet.application.AndroidScheduledTransactionsNotifier
import ru.alexeystarchikov.moneywallet.application.AndroidShortcutsProvider
import ru.alexeystarchikov.moneywallet.application.AndroidSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.AndroidWidgetHelper
import ru.alexeystarchikov.moneywallet.application.ApplicationThemeDetectorImpl
import ru.alexeystarchikov.moneywallet.application.writeToDocument
import ru.alexeystarchikov.moneywallet.biometrics.AndroidBiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.dao.AndroidMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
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
import ru.alexeystarchikov.moneywallet.domain.SaveFileDialog
import ru.alexeystarchikov.moneywallet.domain.ScheduledTransactionsNotifier
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.application.AndroidSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.ShortcutsPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.reports.widget.ReportUpdateWorker
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AndroidAppleAuthLayer
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.MSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.TokenRefreshWorker
import ru.alexeystarchikov.moneywallet.synchronization.data.service.YALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import ru.alexeystarchikov.moneywallet.transactions.widget.TransactionsWidgetUpdateWorker

@OptIn(ExperimentalCoroutinesApi::class)
actual val platformModule = module {
    single {
        val context = get<Context>()
        AndroidSaveFileDialog { source, target -> writeToDocument(context, source, target) }
    }.bind<SaveFileDialog>()
    singleOf(::AndroidCrashLogger).bind<CrashLogger>()
    factoryOf(::AndroidAppServices).bind<AppServices>()
    factoryOf(::AndroidFileManager).bind<FileManager>()
    factoryOf(::AndroidBiometricSystemManager).bind<BiometricSystemManager>()
//    factoryOf(::AppReviewLauncherImpl).bind<AppReviewLauncher>()
    factoryOf(::AndroidMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::AndroidAppAnalytics).bind<AppAnalytics>()
    singleOf(::AndroidCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    factoryOf(::AndroidShortcutsProvider).bind<ShortcutsProvider>()
    factoryOf(::AndroidSystemContactsProvider).bind<SystemContactsProvider>()

    viewModelOf(::AccountsListWidgetViewModel)
    viewModelOf(::AccountWidgetViewModel)
    single {
        AndroidConnectivity()
    }.bind<Connectivity>()
    factoryOf(::AndroidPermissionsController).bind<PermissionsController>()

    // Preferences
    singleOf(::ShortcutsPreferenceSection).bind<PlatformSpecificPreferenceSection>()
    singleOf(::NotificationsPreferencesSection).bind<PlatformSpecificPreferenceSection>()

    singleOf(::AndroidScheduledTransactionsNotifier).bind<ScheduledTransactionsNotifier>()
    singleOf(::AndroidDatabaseMaintenanceNotifier).bind<DatabaseMaintenanceNotifier>()
    singleOf(::AndroidDatabaseBackupNotifier).bind<DatabaseBackupNotifier>()

    singleOf(::ApplicationThemeDetectorImpl).bind<ApplicationThemeDetector>()

//    includes(androidModule)
}

val androidInternalInfrastructureModule = module {
//    factoryOf(::StoreCheck).bind<AppStoreCheck>()
    singleOf(::AndroidAppTracerConfigurator).bind<AppTracerConfigurator>()
    singleOf(::AndroidWidgetHelper).bind<WidgetHelper>()
    factoryOf(::AndroidBackgroundWorkerHelper).bind<BackgroundWorkerHelper>()

    workerOf(::ScheduledTransactionsWorker)
    workerOf(::AccountsListUpdateWorker)
    workerOf(::DatabaseMaintenanceWorker)
    workerOf(::ReportUpdateWorker)
    workerOf(::TransactionsWidgetUpdateWorker)
}

val mobileServicesModule = module {
//    singleOf(::ApplicationUpdateChecker).bind<AppUpdateCheck>()
}

actual val synchronizationModule = module {
    singleOf(::AndroidSynchronizationStatusProvider).bind<SynchronizationStatusProvider>()
    single<SynchronizationAuthenticationProvider>(named("sync-msal")) {
        MSALWrapperImpl(
            name = "SyncMSALWrapper",
            scopes = arrayOf(
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Sync",
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Purchases"
            ),
            timeService = get(),
            context = get(),
            crashLogger = get()
        )
    }
    single<SynchronizationAuthenticationProvider>(named("sync-yal")) {
        YALWrapperImpl(
            clientId = BuildKonfig.YANDEX_CLIENT_ID,
            clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
            scopes = arrayOf(
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Sync",
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Purchases"
            ),
            jwtResult = true,
            context = get(),
            dataStoreFactory = get(),
            client = get(),
            json = get(),
            timeService = get(),
            crashLogger = get()
        )
    }
    single<SynchronizationAuthenticationProvider>(named("sync-apple")) {
        AndroidAppleAuthLayer(
            timeService = get(),
            dataStoreFactory = get(),
            context = get(),
            client = get(),
            crashLogger = get()
        )
    }
    single<AuthLayerWrapper>(named("GenericSync")) {
        GenericALWrapperImpl(
            syncPreferenceAccessor = get(),
            authLayerWrappers = getAll()
        )
    }
    worker {
        SynchronizationWorker(
            context = get(),
            workerParams = get(),
            syncService = get(),
            authWrapper = get(named("GenericSync")),
//            purchaseService = get(),
            httpClient = get(),
            wdb = get(),
            syncPreferenceAccessor = get(),
            appPreferenceAccessor = get(),
            dashboardStorage = get(),
            widgetHelper = get(),
            fileManager = get(),
            appServices = get(),
            analyticsPreferenceAccessor = get(),
            appTracerConfigurator = get(),
            crashLogger = get(),
            appAnalytics = get()
        )
    }
}

actual val databaseModule = module {
    single {
        MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getDatabaseBuilder(get(), "moneywallet.sqlite")
            )
        )
    }.bind<MoneyWalletDatabase>().bind<IMoneyWalletDatabase>()
    single {
        WorkDatabase.createInstance(getDatabaseBuilder(get(), "work.sqlite"))
    }.bind<WorkDatabase>().bind<IWorkDatabase>()
}

actual val cloudBackupModule = module {
    single<CloudStorageAuthenticationProvider>(named("storage-msal")) {
        MSALWrapperImpl(
            name = "OneDriveStorageALWrapper",
            scopes = arrayOf("files.readwrite"),
            timeService = get(),
            context = get(),
            crashLogger = get()
        )
    }
    single<CloudStorageAuthenticationProvider>(named("storage-yal")) {
        YALWrapperImpl(
            clientId = BuildKonfig.YANDEX_CLIENT_ID,
            clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
            scopes = emptyArray(),
            jwtResult = false,
            context = get(),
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
    factoryOf(::AndroidBackupBackgroundJob).bind<BackupBackgroundJob>()
    worker {
        BackupWorker(
            context = get(),
            workerParams = get(),
            wdb = get(),
            processor = get(),
            crashLogger = get()
        )
    }
    worker {
        TokenRefreshWorker(
            context = get(),
            workerParams = get(),
            wrapper = get(named("GenericCloudStorageAuthenticator")),
            crashLogger = get()
        )
    }
}

actual val networkModule = module {
    single<HttpClient> {
        HttpClient(OkHttp.create()) {
            initKtor(this@single)
            install(Logging) {
                logger = Logger.ANDROID
                level = LogLevel.ALL
                filter {
                    it.headers[HttpHeaders.ContentType] != ContentType.Application.OctetStream.toString() &&
                            (it.body as? OutgoingContent.ByteArrayContent)?.contentType != ContentType.Application.OctetStream
                }
            }
        }
    }
}

lateinit var getFlavorModule: () -> Module
