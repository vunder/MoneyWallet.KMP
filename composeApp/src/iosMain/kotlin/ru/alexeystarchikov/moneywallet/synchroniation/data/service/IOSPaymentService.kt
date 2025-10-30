package ru.alexeystarchikov.moneywallet.synchroniation.data.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PaymentService

class IOSPaymentService : PaymentService {
    override suspend fun getExistingPurchase(): Subscription? = null
}