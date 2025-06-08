package ru.alexeystarchikov.moneywallet.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.helpers.GooglePlaySubscriptionHelper
import ru.alexeystarchikov.moneywallet.helpers.GoogleScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper
import ru.alexeystarchikov.moneywallet.helpers.ScanQrCodeLauncher
import ru.alexeystarchikov.moneywallet.synchronization.data.service.GooglePaymentService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

val androidModule = module {
    factoryOf(::GooglePaymentService).bind<PaymentService>()
    singleOf(::GooglePlaySubscriptionHelper).bind<AndroidSubscriptionHelper>()
    factoryOf(::GoogleScanQrCodeLauncher).bind<ScanQrCodeLauncher>()
}