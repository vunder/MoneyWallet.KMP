package ru.alexeystarchikov.moneywallet.main_screen.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.application.AppReviewLauncherImpl
import ru.alexeystarchikov.moneywallet.main_screen.application.AppRateImpl
import ru.alexeystarchikov.moneywallet.main_screen.application.AppRateStorageImpl
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRate
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppRateStorage
import ru.alexeystarchikov.moneywallet.main_screen.domain.AppReviewLauncher

val appRateModule = module {
    singleOf(::AppRateStorageImpl).bind<AppRateStorage>()
    singleOf(::AppRateImpl).bind<AppRate>()
    singleOf(::AppReviewLauncherImpl).bind<AppReviewLauncher>()
}