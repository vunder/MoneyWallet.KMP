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
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.application.IOSAppAnalytics
import ru.alexeystarchikov.moneywallet.application.IOSAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.IOSAppServices
import ru.alexeystarchikov.moneywallet.application.IOSBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.IOSBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.IOSCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.IOSDataStoreFactory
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
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.IOSFileManager
import ru.alexeystarchikov.moneywallet.application.IOSSystemContactsProvider
import ru.alexeystarchikov.moneywallet.application.IOSWidgetHelper
import ru.alexeystarchikov.moneywallet.data.source.location.IOSLocationObserver
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.application.IOSSynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

actual val platformModule = module {
    factoryOf(::IOSAppServices).bind<AppServices>()
    factoryOf(::IOSFileManager).bind<FileManager>()
    factoryOf(::IOSDataStoreFactory).bind<DataStoreFactory>()
    factoryOf(::IOSBackupBackgroundJob).bind<BackupBackgroundJob>()
    factoryOf(::IOSBiometricSystemManager).bind<BiometricSystemManager>()
    factoryOf(::IOSAppReviewLauncher).bind<AppReviewLauncher>()
    factoryOf(::IOSMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::IOSAppAnalytics).bind<AppAnalytics>()
    singleOf(::IOSCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    singleOf(::IOSSynchronizationStatusProvider).bind<SynchronizationStatusProvider>()
    factoryOf(::IOSSystemContactsProvider).bind<SystemContactsProvider>()
    single<AppTracerConfigurator> {
        object : AppTracerConfigurator {
            override fun init(analyticReports: Boolean, crashReports: Boolean) {
            }

            override fun stop() {
            }

            override fun setCrashReportEnabled(value: Boolean) {
            }

            override fun setAnalyticsEnabled(value: Boolean) {
            }
        }
    }
    factoryOf(::IOSWidgetHelper).bind<WidgetHelper>()
    factoryOf(::IOSBackgroundWorkerHelper).bind<BackgroundWorkerHelper>()
    factoryOf(::IOSLocationObserver).bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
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