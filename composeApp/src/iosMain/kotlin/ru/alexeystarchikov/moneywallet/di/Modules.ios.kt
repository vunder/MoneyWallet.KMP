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
import ru.alexeystarchikov.moneywallet.application.IOSAppAnalytics
import ru.alexeystarchikov.moneywallet.application.IOSAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.IOSAppServices
import ru.alexeystarchikov.moneywallet.application.IOSAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.IOSBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.IOSBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.IOSCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.IOSFileManager
import ru.alexeystarchikov.moneywallet.application.IOSPermissionsController
import ru.alexeystarchikov.moneywallet.application.IOSSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.IOSWidgetHelper
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.IOSBiometricSystemManager
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.IOSMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.dao.getWorkDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.IOSLocationObserver
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.IOSScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.main_screen.application.IOSSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.synchroniation.data.service.IOSMSALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchroniation.data.service.IOSPaymentService
import ru.alexeystarchikov.moneywallet.synchroniation.data.service.IOSYALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

actual val platformModule = module {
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
            preferences = get(),
            syncPreferences = get(),
            timeService = get(),
            fileManager = get()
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
    factoryOf(::IOSLocationObserver).bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
    factoryOf(::IOSScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
    factory<ShortcutsProvider> {
        object : ShortcutsProvider {
            override fun shortcutsSupported(): Boolean {
                TODO("Not yet implemented")
            }

            override fun pinningSupported(): Boolean {
                TODO("Not yet implemented")
            }

            override fun getShortcuts(): List<ShortcutsInfo> {
                TODO("Not yet implemented")
            }

            override fun getById(id: String): ShortcutsInfo? {
                TODO("Not yet implemented")
            }

            override fun canAddMoreShortcuts(): Boolean {
                TODO("Not yet implemented")
            }

            override fun pin(id: String) {
                TODO("Not yet implemented")
            }

            override fun add(
                shortText: String,
                longText: String,
                transaction: Transaction,
                tags: List<String?>?
            ): String {
                TODO("Not yet implemented")
            }

            override fun update(
                id: String,
                shortText: String,
                longText: String,
                transaction: Transaction,
                tags: List<String?>?
            ) {
                TODO("Not yet implemented")
            }

            override fun remove(id: String) {
                TODO("Not yet implemented")
            }

            override fun installQrCodeScanShortcut() {
//                TODO("Not yet implemented")
            }

            override fun removeQrCodeScanShortcut() {
//                TODO("Not yet implemented")
            }
        }
    }
    single {
        Connectivity {}
    }.bind<Connectivity>()
    factoryOf(::IOSPaymentService).bind<PaymentService>()
    factoryOf(::IOSPermissionsController).bind<PermissionsController>()
}

actual val databaseModule = module {
    single {
        MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(
                getMoneyWalletDatabaseInternalBuilder("moneywallet.sqlite")
            )
        )
    }.bind<MoneyWalletDatabase>().bind<IMoneyWalletDatabase>()
    single {
        WorkDatabase.createInstance(getWorkDatabaseBuilder("work.sqlite"))
    }.bind<WorkDatabase>().bind<IWorkDatabase>()
}

actual val synchronizationModule = module {
    single<SynchronizationStatusProvider> {
        IOSSynchronizationStatusProvider(
            syncService = get(),
            authenticator = get(named("GenericSync")),
            purchaseService = get(),
            httpClient = get(),
            wdb = get(),
            syncPreferenceAccessor = get(),
            appPreferenceAccessor = get(),
            dashboardStorage = get(),
            widgetHelper = get(),
            fileManager = get(),
            appServices = get(),
            connectivity = get(),
            platform = get()
        )
    }
    single<AuthLayerWrapper>(named("GenericSync")) {
        GenericALWrapperImpl(
            syncPreferenceAccessor = get(),
            msalWrapper = IOSMSALWrapperImpl(
                name = "SyncMSALWrapper",
                scopes = arrayOf(
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
                ),
                timeService = get(),
            ),
            yalWrapper = IOSYALWrapperImpl(
                clientId = BuildKonfig.YANDEX_CLIENT_ID,
                clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                scopes = arrayOf(
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
                ),
                jwtResult = true,
                dataStoreFactory = get(),
                client = get(),
                json = get(),
                timeService = get()
            )
        )
    }
}

actual val cloudBackupModule = module {
    single<AuthLayerWrapper>(named("GenericCloudStorageAuthenticator")) {
        GenericCloudStorageALWrapperImpl(
            preferenceAccessor = get(),
            msalWrapper = IOSMSALWrapperImpl(
                name = "OneDriveStorageALWrapper",
                scopes = arrayOf("files.readwrite"),
                timeService = get(),
            ),
            yalWrapper = IOSYALWrapperImpl(
                clientId = BuildKonfig.YANDEX_CLIENT_ID,
                clientSecret = BuildKonfig.YANDEX_CLIENT_SECRET,
                scopes = emptyArray(),
                jwtResult = false,
                dataStoreFactory = get(),
                client = get(),
                json = get(),
                timeService = get()
            )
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