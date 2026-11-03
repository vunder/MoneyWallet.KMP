package ru.alexeystarchikov.moneywallet.di

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import me.kosert.flowbus.GlobalBus
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.JVMCrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.application.ApplicationThemeDetectorImpl
import ru.alexeystarchikov.moneywallet.application.JVMAppAnalytics
import ru.alexeystarchikov.moneywallet.application.JVMAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.JVMAppServices
import ru.alexeystarchikov.moneywallet.application.JVMAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.JVMBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.JVMBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.JVMCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.JVMFileManager
import ru.alexeystarchikov.moneywallet.application.JVMPermissionsController
import ru.alexeystarchikov.moneywallet.application.JVMSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.application.JVMSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.JVMWidgetHelper
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.JVMBiometricSystemManager
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.JVMMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.getDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.AppUpdateCheck
import ru.alexeystarchikov.moneywallet.preferences.PlatformSpecificPreferenceSection
import ru.alexeystarchikov.moneywallet.domain.UpdateChannelPreference
import ru.alexeystarchikov.moneywallet.preferences.UpdatesPreferenceSection
import ru.alexeystarchikov.moneywallet.domain.ApplicationThemeDetector
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.JVMScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.locationikit.locationKitModule
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.measure.MeasureSdk
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.JVMAppleAuthLayer
import ru.alexeystarchikov.moneywallet.synchronization.data.service.JVMMSALAuthLayer
import ru.alexeystarchikov.moneywallet.synchronization.data.service.JVMPaymentService
import ru.alexeystarchikov.moneywallet.synchronization.data.service.JVMYALAuthLayer
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider

actual val platformModule = module {
    singleOf(::JVMCrashLogger).bind<CrashLogger>()
    factoryOf(::JVMAppServices).bind<AppServices>()
    factoryOf(::JVMFileManager).bind<FileManager>()
    factoryOf(::JVMBiometricSystemManager).bind<BiometricSystemManager>()
    factoryOf(::JVMAppReviewLauncher).bind<AppReviewLauncher>()
    factoryOf(::JVMMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::JVMAppAnalytics).bind<AppAnalytics>()
    singleOf(::JVMCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    factoryOf(::JVMWidgetHelper).bind<WidgetHelper>()
    factoryOf(::JVMBackgroundWorkerHelper).bind<BackgroundWorkerHelper>()
    factoryOf(::JVMScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
    factoryOf(::JVMAppTracerConfigurator).bind<AppTracerConfigurator>()
    factoryOf(::JVMSystemContactsProvider).bind<SystemContactsProvider>()
    factory<ShortcutsProvider> {
        object : ShortcutsProvider {
            override fun shortcutsSupported(): Boolean {
                return false
            }

            override fun pinningSupported(): Boolean {
                return false
            }

            override fun getShortcuts(): List<ShortcutsInfo> {
                return emptyList()
            }

            override fun getById(id: String): ShortcutsInfo? {
                return null
            }

            override fun canAddMoreShortcuts(): Boolean {
                return false
            }

            override fun pin(id: String) {
            }

            override fun add(
                shortText: String,
                longText: String?,
                transaction: Transaction,
                tags: List<String?>?
            ): String {
                GlobalBus.post(ShowSnackbarMessageEvent("Shortcuts are not available yet on desktop"))
                return ""
            }

            override fun update(
                id: String,
                shortText: String,
                longText: String?,
                transaction: Transaction,
                tags: List<String?>?
            ) {
            }

            override fun remove(id: String) {
            }

            override fun installQrCodeScanShortcut() {
                GlobalBus.post(ShowSnackbarMessageEvent("Shortcuts are not available yet on desktop"))
            }

            override fun removeQrCodeScanShortcut() {
            }
        }
    }
    single {
        Connectivity {
            pollingIntervalMs = 5000
            onPollResult { response ->
                Log.d("", "Poll Result: $response")
            }
        }
    }.bind<Connectivity>()
    factoryOf(::JVMPaymentService).bind<PaymentService>()
    factoryOf(::JVMPermissionsController).bind<PermissionsController>()
    singleOf(::AppUpdateCheck)
    singleOf(::UpdateChannelPreference)
    if (!BuildKonfig.IGNORE_UPDATES) {
        singleOf(::UpdatesPreferenceSection).bind<PlatformSpecificPreferenceSection>()
    }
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
        JVMSynchronizationStatusProvider(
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
            crashLogger = get(),
            appAnalytics = get(),
            platform = get()
        )
    }
    single<SynchronizationAuthenticationProvider>(named("sync-msal")) {
        JVMMSALAuthLayer(
            name = "SyncMSALWrapper",
            scopes = arrayOf(
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Sync",
                "api://${BuildKonfig.MSAL_CLIENT_ID}/Purchases"
            ),
            timeService = get(),
            dataStoreFactory = get(),
            crashLogger = get()
        )
    }
    single<SynchronizationAuthenticationProvider>(named("sync-yal")) {
        JVMYALAuthLayer(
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
        JVMAppleAuthLayer(
            timeService = get(),
            dataStoreFactory = get(),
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
}

actual val cloudBackupModule = module {
    single<CloudStorageAuthenticationProvider>(named("storage-msal")) {
        JVMMSALAuthLayer(
            name = "OneDriveStorageALWrapper",
            scopes = arrayOf("files.readwrite"),
            timeService = get(),
            dataStoreFactory = get(),
            crashLogger = get()
        )
    }
    single<CloudStorageAuthenticationProvider>(named("storage-yal")) {
        JVMYALAuthLayer(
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
    factory<BackupBackgroundJob> {
        JVMBackupBackgroundJob(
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
            fileManager = get(),
            crashLogger = get()
        )
    }
}

actual val networkModule = module {
    single<HttpClient> {
        HttpClient(OkHttp.create()) {
            initKtor(this@single)
            install(Logging) {
                logger = Logger.SIMPLE
                level = LogLevel.ALL
                filter {
                    it.headers[HttpHeaders.ContentType] != ContentType.Application.OctetStream.toString()
                            && (it.body as? OutgoingContent.ByteArrayContent)?.contentType != ContentType.Application.OctetStream
                            && it.url.host != "sync-api.money-wallet.net"
                }
            }
            install(MeasureSdk.InterceptorKtorPlugin)
        }
    }
}
