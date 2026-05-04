package ru.alexeystarchikov.moneywallet.synchronization.data.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

class RuStorePaymentService : PaymentService {
    override suspend fun getExistingPurchase(): Subscription? = null
}
