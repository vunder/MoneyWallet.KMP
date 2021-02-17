package ru.alexeystarchikov.moneywallet.synchronization.domain.service

interface PurchaseService {
    fun huaweiPurchase(token: String, purchaseData: String, purchaseSignature: String, isFree: Boolean)
    fun licenseStatus()
}
