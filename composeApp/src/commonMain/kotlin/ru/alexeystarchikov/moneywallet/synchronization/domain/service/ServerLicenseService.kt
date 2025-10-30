package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.*

interface ServerLicenseService {
    suspend fun purchase(authHeader: String, model: Subscription): DataResponse<PurchaseResponse>

    suspend fun huaweiPurchase(authHeader: String, model: HuaweiPurchaseModel): DataResponse<HuaweiPurchaseResponse>
    suspend fun googlePurchase(authHeader: String, model: GooglePurchaseModel): DataResponse<GooglePurchaseResponse>

    suspend fun rustorePurchase(
        authHeader: String,
        model: RuStorePurchaseModel
    ): DataResponse<RuStorePurchaseResponse>

    suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse>
}
