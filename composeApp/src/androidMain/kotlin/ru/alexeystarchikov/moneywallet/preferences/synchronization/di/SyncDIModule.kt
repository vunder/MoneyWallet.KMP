package ru.alexeystarchikov.moneywallet.preferences.synchronization.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.preferences.synchronization.application.SynchronizationWorkerConfiguratorImpl
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SynchronizationWorkerConfigurator

val syncDiModule = module {
    singleOf(::SynchronizationWorkerConfiguratorImpl).bind<SynchronizationWorkerConfigurator>()
}