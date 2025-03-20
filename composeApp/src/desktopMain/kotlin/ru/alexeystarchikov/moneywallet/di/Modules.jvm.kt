package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.appAbout.AppServices
import ru.alexeystarchikov.moneywallet.appAbout.AppServicesImpl

actual val platformModule: Module = module {
    singleOf(::AppServicesImpl).bind<AppServices>()
}
