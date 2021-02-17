package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseResponse

interface PurchaseService {
    suspend fun huaweiPurchase(token: String, purchaseData: String, purchaseSignature: String, isFree: Boolean): DataResponse<HuaweiPurchaseResponse>
    fun licenseStatus()
}
