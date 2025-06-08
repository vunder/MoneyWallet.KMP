package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper
import ru.alexeystarchikov.moneywallet.helpers.HuaweiScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.helpers.HuaweiSubscriptionHelper
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.synchronization.data.service.HuaweiPaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

val androidModule = module {
    factoryOf(::HuaweiPaymentService).bind<PaymentService>()
    singleOf(::HuaweiSubscriptionHelper).bind<AndroidSubscriptionHelper>()
    factoryOf(::HuaweiScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
}