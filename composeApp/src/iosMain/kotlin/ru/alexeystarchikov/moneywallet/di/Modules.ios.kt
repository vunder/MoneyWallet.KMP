package ru.alexeystarchikov.moneywallet.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.application.IOSAppAnalytics
import ru.alexeystarchikov.moneywallet.application.IOSAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.IOSAppServices
import ru.alexeystarchikov.moneywallet.application.IOSAppTracerConfigurator
import ru.alexeystarchikov.moneywallet.application.IOSBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.IOSBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.IOSCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.IOSFileManager
import ru.alexeystarchikov.moneywallet.application.IOSSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.IOSWidgetHelper
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.IOSBiometricSystemManager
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
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseCheckState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

actual val platformModule = module {
    factoryOf(::IOSAppServices).bind<AppServices>()
    factoryOf(::IOSFileManager).bind<FileManager>()
    factoryOf(::IOSBackupBackgroundJob).bind<BackupBackgroundJob>()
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
    singleOf(::IOSSynchronizationStatusProvider).bind<SynchronizationStatusProvider>()
    single<PurchaseService> {
        object : PurchaseService {
            override suspend fun huaweiPurchase(
                authHeader: String,
                model: HuaweiPurchaseModel
            ): DataResponse<HuaweiPurchaseResponse> {
                TODO("Not yet implemented")
            }

            override suspend fun googlePurchase(
                authHeader: String,
                model: GooglePurchaseModel
            ): DataResponse<GooglePurchaseResponse> {
                TODO("Not yet implemented")
            }

            override suspend fun rustorePurchase(
                authHeader: String,
                model: RuStorePurchaseModel
            ): DataResponse<RuStorePurchaseResponse> {
                TODO("Not yet implemented")
            }

            override suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse> {
                return DataResponse<LicenseStatusResponse>(false, "", null, null)
            }
        }
    }
    single<LicenseService> {
        object : LicenseService {
            override val licenseStatus: SharedFlow<LicenseStatusResponse?> =
                MutableStateFlow<LicenseStatusResponse?>(null).asSharedFlow()
            override val licenseDataStatus: SharedFlow<DataResponse<LicenseStatusResponse>> =
                MutableStateFlow(
                    DataResponse<LicenseStatusResponse>(
                        false,
                        "",
                        null,
                        null
                    )
                ).asSharedFlow()
            override val currentStatus: LicenseCheckState = LicenseCheckState.Unknown
            override val status: SharedFlow<LicenseCheckState> =
                MutableStateFlow(LicenseCheckState.Unknown).asSharedFlow()

            override suspend fun init() {
                TODO("Not yet implemented")
            }

            override suspend fun refreshLicenceStatus() {
                TODO("Not yet implemented")
            }

            override suspend fun savedLicense(): LicenseStatusResponse? {
                TODO("Not yet implemented")
            }

            override suspend fun resetSavedLicense() {
                TODO("Not yet implemented")
            }

        }
    }
    single<AuthLayerWrapper>(named("GenericSync")) {
        object : AuthLayerWrapper {
            override val state: Flow<AuthState> = flowOf(AuthState.None)
            override val currentState: AuthState = AuthState.None
            override val authHeader: String = ""
            override val userId: String = ""

            override suspend fun initialize(canUseInteractiveFlow: Boolean): Boolean {
                return false
            }

            override suspend fun initialize(): Boolean {
                return false
            }

            override fun signOut(): Flow<Boolean> {
                return flowOf(false)
            }
        }
    }
    single<AuthLayerWrapper>(named("GenericCloudStorageAuthenticator")) {
        object : AuthLayerWrapper {
            override val state: Flow<AuthState> = flowOf(AuthState.None)
            override val currentState: AuthState = AuthState.None
            override val authHeader: String = ""
            override val userId: String = ""

            override suspend fun initialize(canUseInteractiveFlow: Boolean): Boolean {
                return false
            }

            override suspend fun initialize(): Boolean {
                return false
            }

            override fun signOut(): Flow<Boolean> {
                return flowOf(false)
            }
        }
    }
}

actual val networkModule = module {
    single<HttpClient> {
        HttpClient(Darwin.create()) {
            install(ContentNegotiation) {
                json(get<Json>())
            }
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