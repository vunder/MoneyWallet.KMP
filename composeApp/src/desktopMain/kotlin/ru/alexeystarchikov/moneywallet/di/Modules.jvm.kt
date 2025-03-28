package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.appAbout.AppServices
import ru.alexeystarchikov.moneywallet.appAbout.AppServicesImpl
import ru.alexeystarchikov.moneywallet.application.BackupBackgroundJobImpl
import ru.alexeystarchikov.moneywallet.application.DataStoreFactoryImpl
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.preferences.database.application.FileManagerImpl
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager

actual val platformModule = module {
    singleOf(::AppServicesImpl).bind<AppServices>()
    singleOf(::FileManagerImpl).bind<FileManager>()
    singleOf(::DataStoreFactoryImpl).bind<DataStoreFactory>()
    factoryOf(::BackupBackgroundJobImpl).bind<BackupBackgroundJob>()
}
