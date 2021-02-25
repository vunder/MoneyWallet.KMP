package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.HuaweiPurchaseResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse

interface PurchaseService {
    suspend fun huaweiPurchase(authHeader: String, purchaseData: String, purchaseSignature: String, isFree: Boolean): DataResponse<HuaweiPurchaseResponse>
    suspend fun googlePurchase(authHeader: String, purchaseToken: String, subscriptionId: String, isFree: Boolean): DataResponse<GooglePurchaseResponse>
    suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse>
}
