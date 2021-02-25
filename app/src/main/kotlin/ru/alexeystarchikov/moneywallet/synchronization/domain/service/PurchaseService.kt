package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse

interface PurchaseService {
    suspend fun huaweiPurchase(authHeader: String, purchaseData: String, purchaseSignature: String, isFree: Boolean): DataResponse<HuaweiPurchaseResponse>
    suspend fun googlePurchase(authHeader: String, orderId: String, isAutoRenewal: Boolean, purchaseToken: String, signature: String, sku: String, purchaseTime: Long, originJson: String, purchaseState: Int, developerPayload: String): DataResponse<GooglePurchaseResponse>
    suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse>
}
