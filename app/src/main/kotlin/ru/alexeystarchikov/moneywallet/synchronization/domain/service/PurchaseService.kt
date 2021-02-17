package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseResponse

interface PurchaseService {
    fun huaweiPurchase(token: String, purchaseData: String, purchaseSignature: String, isFree: Boolean): HuaweiPurchaseResponse
    fun licenseStatus()
}
