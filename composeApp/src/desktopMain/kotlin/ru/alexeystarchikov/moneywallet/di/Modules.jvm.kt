package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.application.JVMAppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.application.JVMAppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.JVMAppServices
import ru.alexeystarchikov.moneywallet.application.JVMBackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.application.JVMBackupBackgroundJob
import ru.alexeystarchikov.moneywallet.application.JVMCustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.application.JVMDataStoreFactory
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.JVMBiometricSystemManager
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.JVMMoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.getMoneyWalletDatabaseInternalBuilder
import ru.alexeystarchikov.moneywallet.dao.getWorkDatabaseBuilder
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.application.JVMFileManager
import ru.alexeystarchikov.moneywallet.application.JVMWidgetHelper
import ru.alexeystarchikov.moneywallet.data.source.location.JVMLocationObserver
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper

actual val platformModule = module {
    factoryOf(::JVMAppServices).bind<AppServices>()
    factoryOf(::JVMFileManager).bind<FileManager>()
    factoryOf(::JVMDataStoreFactory).bind<DataStoreFactory>()
    factoryOf(::JVMBackupBackgroundJob).bind<BackupBackgroundJob>()
    factoryOf(::JVMBiometricSystemManager).bind<BiometricSystemManager>()
    factoryOf(::JVMAppReviewLauncher).bind<AppReviewLauncher>()
    factoryOf(::JVMMoneyWalletInternalDatabaseBuilderFactory).bind<MoneyWalletInternalDatabaseBuilderFactory>()
    singleOf(::JVMAppAnalytics).bind<AppAnalytics>()
    singleOf(::JVMCustomReportStorageProvider).bind<CustomReportStorageProvider>()
    factoryOf(::JVMWidgetHelper).bind<WidgetHelper>()
    factoryOf(::JVMBackgroundWorkerHelper).bind<BackgroundWorkerHelper>()
    factoryOf(::JVMLocationObserver).bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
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

actual val synchronizationModule = module { }