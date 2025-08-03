package ru.alexeystarchikov.moneywallet.di

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.AppStoreCheck
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.StoreCheck
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListUpdateWorker
import ru.alexeystarchikov.moneywallet.accounts_list_widget.application.AccountsListWidgetViewModel
import ru.alexeystarchikov.moneywallet.application.AndroidAppAnalytics
import ru.alexeystarchikov.moneywallet.application.AndroidAppServices
import ru.alexeystarchikov.moneywallet.application.AndroidAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.AndroidBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.AndroidBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.AndroidCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.AndroidFileManager
import ru.alexeystarchikov.moneywallet.application.AndroidPermissionsController
import ru.alexeystarchikov.moneywallet.application.AndroidShortcutsProvider
import ru.alexeystarchikov.moneywallet.application.AndroidSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.AndroidWidgetHelper
import ru.alexeystarchikov.moneywallet.application.AppReviewLauncherImpl
import ru.alexeystarchikov.moneywallet.biometrics.AndroidBiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.dao.AndroidMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.dao.getWorkDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserverImpl
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.domain.ApplicationUpdateChecker
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.application.AndroidSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.preferences.PreferencePlacementStrategy
import ru.alexeystarchikov.moneywallet.preferences.VisibilityClass
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import ru.alexeystarchikov.moneywallet.preferences.presentation.NotificationsPreferencesContent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.reports.widget.ReportUpdateWorker
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.ScheduledTransactionsWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.MSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.YALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.transactions.widget.TransactionsWidgetUpdateWorker

@OptIn(ExperimentalCoroutinesApi::class)
actual val platformModule = module {
    factoryOf(::AndroidAppServices).bind<AppServices>()
    factoryOf(::AndroidFileManager).bind<FileManager>()
    factoryOf(::AndroidBiometricSystemManager).bind<BiometricSystemManager>()
    factoryOf(::AppReviewLauncherImpl).bind<AppReviewLauncher>()
    factoryOf(::AndroidMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::AndroidAppAnalytics).bind<AppAnalytics>()
    singleOf(::AndroidCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    factoryOf(::AndroidShortcutsProvider).bind<ShortcutsProvider>()
    factoryOf(::AndroidSystemContactsProvider).bind<SystemContactsProvider>()

    viewModelOf(::AccountsListWidgetViewModel)
    single {
        AndroidConnectivity()
    }.bind<Connectivity>()
    factoryOf(::AndroidPermissionsController).bind<PermissionsController>()

    // Preferences
    single<PlatformSpecificPreferenceSection> {
        object : PlatformSpecificPreferenceSection {
            override val name: String = "notifications"

            @Composable
            override fun title(): String =
                stringResource(ru.alexeystarchikov.moneywallet.R.string.prefs_notifications)

            @Composable
            override fun description(): String =
                stringResource(ru.alexeystarchikov.moneywallet.R.string.prefs_notifications_description)

            @Composable
            override fun icon() {
                Icon(Icons.Default.Notifications, null)
            }

            override val placement: PreferenceScreen = PreferenceScreen.Analytics
            override val placementStrategy: PreferencePlacementStrategy =
                PreferencePlacementStrategy.Before
            override val visibilityClass: VisibilityClass = VisibilityClass.Extended
            override val navigationRoute: String = "prefs-notifications"

            @Composable
            override fun Preferences(modifier: Modifier) {
                NotificationsPreferencesContent(modifier)
            }
        }
    }
    includes(androidModule)
}

val androidInternalInfrastructureModule = module {
    factoryOf(::StoreCheck).bind<AppStoreCheck>()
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
    single {
        LocationObserverImpl(
            get(),
            true
        )
    }
        .bind<ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver>()
        .bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
    singleOf(::ApplicationUpdateChecker).bind<AppUpdateCheck>()
}

actual val synchronizationModule = module {
    singleOf(::AndroidSynchronizationStatusProvider).bind<SynchronizationStatusProvider>()
    single<AuthLayerWrapper>(named("GenericSync")) {
        GenericALWrapperImpl(
            get(),
            MSALWrapperImpl(
                name = "SyncMSALWrapper",
                scopes = arrayOf(
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
                ),
                timeService = get(),
                context = get()
            ),
            YALWrapperImpl(
                clientId = BuildKonfig.YANDEX_CLIENT_ID,
                clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                scopes = arrayOf(
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
                ),
                jwtResult = true,
                context = get(),
                dataStoreFactory = get(),
                client = get(),
                json = get(),
                timeService = get()
            )
        )
    }
    worker {
        SynchronizationWorker(
            get(),
            get(),
            get(),
            get(named("GenericSync")),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get()
        )
    }
}

actual val databaseModule = module {
    single {
        MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getMoneyWalletDatabaseInternalBuilder(get(), "moneywallet.sqlite")
            )
        )
    }.bind<MoneyWalletDatabase>().bind<IMoneyWalletDatabase>()
    single {
        WorkDatabase.createInstance(getWorkDatabaseBuilder(get(), "work.sqlite"))
    }.bind<WorkDatabase>().bind<IWorkDatabase>()
}

actual val cloudBackupModule = module {
    single<AuthLayerWrapper>(named("GenericCloudStorageAuthenticator")) {
        GenericCloudStorageALWrapperImpl(
            get(),
            MSALWrapperImpl(
                name = "OneDriveStorageALWrapper",
                scopes = arrayOf("files.readwrite"),
                timeService = get(),
                context = get()
            ),
            YALWrapperImpl(
                clientId = BuildKonfig.YANDEX_CLIENT_ID,
                clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                scopes = emptyArray(),
                jwtResult = false,
                context = get(),
                dataStoreFactory = get(),
                client = get(),
                json = get(),
                timeService = get()
            )
        )
    }
    factoryOf(::AndroidBackupBackgroundJob).bind<BackupBackgroundJob>()
    worker {
        BackupWorker(
            context = get(),
            workerParams = get(),
            authenticator = get(named("GenericCloudStorageAuthenticator")),
            wdb = get(),
            database = get(),
            preferencesToBackup = getAll(),
            reportEnumerator = get(),
            storageProvider = get(),
            cloudStorageFactory = get(),
            preferences = get(),
            syncPreferences = get(),
            timeService = get(),
            fileManager = get()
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