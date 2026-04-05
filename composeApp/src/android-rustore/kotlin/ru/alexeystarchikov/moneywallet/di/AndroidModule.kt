package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.helpers.GoogleScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.locationkit_rustore.LocationObserverImpl
import ru.alexeystarchikov.moneywallet.map.LocationSelectUseCase
import ru.alexeystarchikov.moneywallet.map.TransactionsOnMapUseCase
import ru.alexeystarchikov.moneywallet.map_google.presentation.GoogleLocationSelectUseCase
import ru.alexeystarchikov.moneywallet.map_google.presentation.GoogleTransactionsOnMapUseCase
import ru.alexeystarchikov.moneywallet.synchronization.data.service.RuStorePaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

val androidModule = module {
    factoryOf(::RuStorePaymentService).bind<PaymentService>()
    factoryOf(::GoogleScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
    singleOf(::GoogleLocationSelectUseCase).bind<LocationSelectUseCase>()
    singleOf(::GoogleTransactionsOnMapUseCase).bind<TransactionsOnMapUseCase>()
    single {
        LocationObserverImpl(
            get(),
            true,
            get()
        )
    }
        .bind<ru.alexeystarchikov.moneywallet.locationikit.LocationObserver>()
        .bind<ru.alexeystarchikov.moneywallet.domain.LocationObserver>()
}
