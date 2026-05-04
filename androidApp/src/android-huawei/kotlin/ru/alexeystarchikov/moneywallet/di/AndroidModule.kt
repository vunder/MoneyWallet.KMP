package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.helpers.HuaweiScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.locationkit_huawei.LocationObserverImpl
import ru.alexeystarchikov.moneywallet.map.LocationSelectUseCase
import ru.alexeystarchikov.moneywallet.map.TransactionsOnMapUseCase
import ru.alexeystarchikov.moneywallet.map_huawei.presentation.HuaweiLocationSelectUseCase
import ru.alexeystarchikov.moneywallet.map_huawei.presentation.HuaweiTransactionsOnMapUseCase
import ru.alexeystarchikov.moneywallet.synchronization.data.service.HuaweiPaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

val androidModule = module {
    factoryOf(::HuaweiPaymentService).bind<PaymentService>()
    factoryOf(::HuaweiScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
    singleOf(::HuaweiLocationSelectUseCase).bind<LocationSelectUseCase>()
    singleOf(::HuaweiTransactionsOnMapUseCase).bind<TransactionsOnMapUseCase>()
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
