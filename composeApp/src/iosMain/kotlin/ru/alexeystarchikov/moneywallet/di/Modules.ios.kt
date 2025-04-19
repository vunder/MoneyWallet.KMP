package ru.alexeystarchikov.moneywallet.di

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.application.IOSAppAnalytics
import ru.alexeystarchikov.moneywallet.application.IOSAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.IOSAppServices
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
import ru.alexeystarchikov.moneywallet.domain.FileManager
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
    }
}