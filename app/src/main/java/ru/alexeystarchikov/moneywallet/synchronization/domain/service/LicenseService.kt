package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import android.content.Context
import kotlinx.coroutines.flow.SharedFlow
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.AmazonPurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse

interface LicenseService {
    val licenseStatus: SharedFlow<LicenseStatusResponse?>
    val licenseDataStatus: SharedFlow<DataResponse<LicenseStatusResponse>>
    val currentStatus: LicenseCheckState
    val status: SharedFlow<LicenseCheckState>

    suspend fun init(context: Context)
    suspend fun refreshLicenceStatus(context: Context)
    suspend fun savedLicense(context: Context): LicenseStatusResponse?
    suspend fun resetSavedLicense(context: Context)

    suspend fun getGooglePurchase(context: Context, productId: String): GooglePurchaseModel? = null
    suspend fun getHuaweiPurchase(context: Context, productId: String): Pair<String, String>? = null
    suspend fun getAmazonPurchase(context: Context, productId: String): AmazonPurchaseModel? = null
}
