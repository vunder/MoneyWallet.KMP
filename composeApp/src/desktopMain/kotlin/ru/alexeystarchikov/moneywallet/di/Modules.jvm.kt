package ru.alexeystarchikov.moneywallet.di

import dev.jordond.connectivity.Connectivity
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.application.JVMAppAnalytics
import ru.alexeystarchikov.moneywallet.application.JVMAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.JVMAppServices
import ru.alexeystarchikov.moneywallet.application.JVMAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.JVMBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.JVMBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.JVMCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.JVMFileManager
import ru.alexeystarchikov.moneywallet.application.JVMSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.application.JVMSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.JVMWidgetHelper
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.JVMBiometricSystemManager
import ru.alexeystarchikov.moneywallet.cloud.GenericCloudStorageALWrapperImpl
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.JVMMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.dao.getWorkDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.JVMLocationObserver
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.JVMScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GenericALWrapperImpl
import ru.alexeystarchikov.moneywallet.synchronization.data.service.JVMMSALAuthLayerBase
import ru.alexeystarchikov.moneywallet.synchronization.data.service.JVMPaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

actual val platformModule = module {
    factoryOf(::JVMAppServices).bind<AppServices>()
    factoryOf(::JVMFileManager).bind<FileManager>()
    factoryOf(::JVMBackupBackgroundJob).bind<BackupBackgroundJob>()
    factoryOf(::JVMBiometricSystemManager).bind<BiometricSystemManager>()
    factoryOf(::JVMAppReviewLauncher).bind<AppReviewLauncher>()
    factoryOf(::JVMMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::JVMAppAnalytics).bind<AppAnalytics>()
    singleOf(::JVMCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    factoryOf(::JVMWidgetHelper).bind<WidgetHelper>()
    factoryOf(::JVMBackgroundWorkerHelper).bind<BackgroundWorkerHelper>()
    factoryOf(::JVMLocationObserver).bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
    factoryOf(::JVMScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
    factoryOf(::JVMAppTracerConfigurator).bind<AppTracerConfigurator>()
    factoryOf(::JVMSystemContactsProvider).bind<SystemContactsProvider>()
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
        Connectivity {
            pollingIntervalMs = 5000
            onPollResult { response ->
                Log.d("", "Poll Result: $response")
            }
        }
    }.bind<Connectivity>()
    factoryOf(::JVMPaymentService).bind<PaymentService>()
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
    singleOf(::JVMSynchronizationStatusProvider).bind<SynchronizationStatusProvider>()
    single<AuthLayerWrapper>(named("GenericSync")) {
        GenericALWrapperImpl(
            syncPreferenceAccessor = get(),
            msalWrapper = JVMMSALAuthLayerBase(
                name = "SyncMSALWrapper",
                scopes = arrayOf(
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
                    "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
                ),
                timeService = get(),
                dataStoreFactory = get()
            ),
//        YALWrapperImpl(
//            scopes = arrayOf(
//                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync",
//                "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases"
//            ),
//            jwtResult = true,
//            context = get(),
//            dataStoreFactory = get(),
//            client = get(),
//            json = get(),
//            timeService = get()
//        )
            yalWrapper = object : AuthLayerWrapper {
                override val state: Flow<AuthState>
                    get() = TODO("Not yet implemented")
                override val currentState: AuthState
                    get() = TODO("Not yet implemented")
                override val authHeader: String
                    get() = TODO("Not yet implemented")
                override val userId: String
                    get() = TODO("Not yet implemented")

                override suspend fun initialize(canUseInteractiveFlow: Boolean): Boolean {
                    TODO("Not yet implemented")
                }

                override suspend fun initialize(): Boolean {
                    TODO("Not yet implemented")
                }

                override fun signOut(): Flow<Boolean> {
                    TODO("Not yet implemented")
                }
            }
        )
    }
}

actual val cloudBackupModule = module {
    single<AuthLayerWrapper>(named("GenericCloudStorageAuthenticator")) {
        GenericCloudStorageALWrapperImpl(
            get(),
            JVMMSALAuthLayerBase(
                name = "OneDriveStorageALWrapper",
                scopes = arrayOf("files.readwrite"),
                timeService = get(),
                dataStoreFactory = get()
            ),
//            YALWrapperImpl(
//                scopes = emptyArray(),
//                jwtResult = false,
//                context = get(),
//                dataStoreFactory = get(),
//                client = get(),
//                json = get(),
//                timeService = get()
//            )
            get()
        )
    }
}

actual val networkModule = module {
    single<HttpClient> {
        HttpClient(OkHttp.create()) {
            install(ContentNegotiation) {
                json(get<Json>())
            }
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