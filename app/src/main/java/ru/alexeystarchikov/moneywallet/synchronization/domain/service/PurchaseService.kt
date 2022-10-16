package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.*

interface PurchaseService {
    suspend fun huaweiPurchase(authHeader: String, model: HuaweiPurchaseModel): DataResponse<HuaweiPurchaseResponse>
    suspend fun googlePurchase(authHeader: String, model: GooglePurchaseModel): DataResponse<GooglePurchaseResponse>
    suspend fun amazonPurchase(
        authHeader: String,
        model: AmazonPurchaseModel
    ): DataResponse<AmazonPurchaseResponse>

    suspend fun rustorePurchase(
        authHeader: String,
        model: RuStorePurchaseModel
    ): DataResponse<RuStorePurchaseResponse>

    suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse>
}
