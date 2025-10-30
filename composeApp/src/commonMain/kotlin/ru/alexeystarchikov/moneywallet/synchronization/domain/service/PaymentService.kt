package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription

interface PaymentService {
    suspend fun getExistingPurchase(): Subscription?
}