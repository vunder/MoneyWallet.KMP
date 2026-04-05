package ru.alexeystarchikov.moneywallet.locationikit

import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

actual val locationKitModule = module {
    factoryOf(::IOSLocationObserver).bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
}
