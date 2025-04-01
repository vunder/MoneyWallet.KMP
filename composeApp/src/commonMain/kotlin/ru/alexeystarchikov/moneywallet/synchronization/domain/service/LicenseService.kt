package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import kotlinx.coroutines.flow.SharedFlow
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel

interface LicenseService {
    val licenseStatus: SharedFlow<LicenseStatusResponse?>
    val licenseDataStatus: SharedFlow<DataResponse<LicenseStatusResponse>>
    val currentStatus: LicenseCheckState
    val status: SharedFlow<LicenseCheckState>

    suspend fun init()
    suspend fun refreshLicenceStatus()
    suspend fun savedLicense(): LicenseStatusResponse?
    suspend fun resetSavedLicense()

    suspend fun getGooglePurchase(productId: String): GooglePurchaseModel? = null
    suspend fun getHuaweiPurchase(productId: String): Pair<String, String>? = null
    suspend fun getRuStorePurchase(productId: String): RuStorePurchaseModel? =
        null
}
