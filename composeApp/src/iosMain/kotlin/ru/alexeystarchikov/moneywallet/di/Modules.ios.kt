package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.appAbout.AppServices
import ru.alexeystarchikov.moneywallet.appAbout.AppServicesImpl
import ru.alexeystarchikov.moneywallet.application.AppReviewLauncherImpl
import ru.alexeystarchikov.moneywallet.application.BackupBackgroundJobImpl
import ru.alexeystarchikov.moneywallet.application.DataStoreFactoryImpl
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManager
import ru.alexeystarchikov.moneywallet.biometrics.BiometricSystemManagerImpl
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher
import ru.alexeystarchikov.moneywallet.preferences.database.application.FileManagerImpl
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager

actual val platformModule = module {
    factoryOf(::AppServicesImpl).bind<AppServices>()
    factoryOf(::FileManagerImpl).bind<FileManager>()
    factoryOf(::DataStoreFactoryImpl).bind<DataStoreFactory>()
    factoryOf(::BackupBackgroundJobImpl).bind<BackupBackgroundJob>()
    factoryOf(::BiometricSystemManagerImpl).bind<BiometricSystemManager>()
    factoryOf(::AppReviewLauncherImpl).bind<AppReviewLauncher>()
}
